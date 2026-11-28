package com.quickbite.payment.service;

import java.math.BigDecimal;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.quickbite.payment.dto.CreatePaymentRequest;
import com.quickbite.payment.dto.CreatePaymentResponse;
import com.quickbite.payment.dto.OrderResponse;
import com.quickbite.payment.dto.PaymentResponse;
import com.quickbite.payment.dto.VerifyPaymentRequest;
import com.quickbite.payment.entity.Payment;
import com.quickbite.payment.entity.PaymentMethod;
import com.quickbite.payment.entity.PaymentStatus;
import com.quickbite.payment.entity.RazorpayPaymentStatus;
import com.quickbite.payment.event.PaymentSucceededEvent;
import com.quickbite.payment.exception.InvalidOrderDataException;
import com.quickbite.payment.exception.InvalidOrderStateException;
import com.quickbite.payment.exception.InvalidPaymentAmountException;
import com.quickbite.payment.exception.OrderNotFoundException;
import com.quickbite.payment.exception.PaymentAlreadyProcessedException;
import com.quickbite.payment.exception.PaymentNotFoundException;
import com.quickbite.payment.exception.PaymentVerificationException;
import com.quickbite.payment.kafka.PaymentEventProducer;
import com.quickbite.payment.repository.PaymentRepository;
import com.razorpay.Order;
import com.razorpay.RazorpayException;

import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;


 
@Service
public class PaymentService {
	
	@Value("${razorpay.key.id}")
	private String razorpayKeyId;

	private final PaymentRepository paymentRepository;
	private final OrderClient orderClient;
	private final RazorpayService razorpayService;
	
	private final PaymentEventProducer eventProducer;
	
	private final PaymentOutboxService paymentOutboxService;

	public PaymentService(PaymentRepository paymentRepository, OrderClient orderClient,
			RazorpayService razorpayService,
			PaymentEventProducer eventProducer,PaymentOutboxService paymentOutboxService) {
		super();
		this.paymentRepository = paymentRepository;
		this.orderClient=orderClient;
		this.razorpayService=razorpayService;
		this.eventProducer=eventProducer;
		this.paymentOutboxService=paymentOutboxService;
	}
	
	public PaymentResponse getPaymentById(Long paymentId) {
		
		Payment payment=paymentRepository.findById(paymentId).orElseThrow(()->
		new PaymentNotFoundException("payment not found"));
		
		return mapToPaymentResponse(payment);
	}
	
	@Transactional(readOnly = true)
	public List<PaymentResponse>  getPaymentsByOrderId(Long orderId){
		
		return paymentRepository.findAllByOrderId(orderId).stream().map(this::mapToPaymentResponse).toList();
	}
	
	
	public OrderResponse validateOrder(CreatePaymentRequest paymentRequest) {
		
		OrderResponse order=orderClient.getOrderById(paymentRequest.getOrderId());
		
		
		if(order==null) {
			throw new OrderNotFoundException("order not found");
		}
		
		if(!"PENDING".equals(order.getOrderStatus())) {
			throw new InvalidOrderStateException("payment is not allowed for order status: " + order.getOrderStatus());
		}
		
		if(order.getTotalAmount() ==null || order.getTotalAmount().compareTo(BigDecimal.ZERO) <=0) {
			throw new InvalidPaymentAmountException("invalid order amount");
		}
		
		if(order.getUserId()==null) {
			throw new InvalidOrderDataException("user not found");
		}
		
		return order;
	}
	
	public void findDuplicatePayment(Long orderId) {
		
		 List<Payment>  payments=paymentRepository.findAllByOrderId(orderId);
		 
		 
		 for(Payment payment:payments) {
			 
			 
			 if(payment.getStatus()==PaymentStatus.SUCCESS || payment.getStatus()==PaymentStatus.REFUNDED) {
				 throw new PaymentAlreadyProcessedException("order is already paid :" + orderId);
			 }
			 
			 
			 
			 if(payment.getStatus()==PaymentStatus.CREATED || payment.getStatus()==PaymentStatus.PENDING) {
				 throw new PaymentAlreadyProcessedException("payment is in progress for order : " + orderId);
			 }
		 }
	}

	
	@Transactional
	public CreatePaymentResponse createPayment(CreatePaymentRequest request) throws RazorpayException {
		
		OrderResponse order=validateOrder(request);
		
		findDuplicatePayment(order.getOrderId());
		
		if(request.getPaymentMethod()!=PaymentMethod.RAZORPAY) {
			throw new IllegalArgumentException("only razorpay is supported");
		}
		
		Order razorpayorder=razorpayService.createRazorpayOrder(order.getTotalAmount(),"INR");
		
		Payment payment=new Payment();
		
		payment.setOrderId(order.getOrderId());
		payment.setCurrency("INR");
		payment.setUserId(order.getUserId());
		payment.setPaymentMethod(PaymentMethod.RAZORPAY);
		payment.setAmount(order.getTotalAmount());
		//from razor pay
		payment.setRazorpayOrderId(razorpayorder.get("id"));
		
		payment.setStatus(PaymentStatus.CREATED);
		
		
		Payment saved=paymentRepository.save(payment);
		
		return mapToCreatePaymentResponse(saved);
		
		
	}
	
	@Transactional(rollbackFor = Exception.class)
	public PaymentResponse verifyPayment(VerifyPaymentRequest request) throws RazorpayException {
		
		//verify the signature
		Payment payment=verifyPaymentSignature(request);
		
		
		if(payment.getStatus()==PaymentStatus.SUCCESS) {
			if(request.getRazorpayPaymentId().equals(payment.getRazorpayPaymentId())) {
				return mapToPaymentResponse(payment);
			}
			
			throw new PaymentAlreadyProcessedException("Payment already procceesd with different Razorpay Payment id");
		}
		
		//only pending and created state can be success
		if(payment.getStatus()!=PaymentStatus.CREATED && payment.getStatus()!=PaymentStatus.PENDING) {
			
			throw new PaymentVerificationException("payment cannot be verified : " + payment.getStatus());
		}
		
		
//		OrderResponse order = orderClient.getOrderById(payment.getOrderId());
//
//		if (order == null || !"PENDING".equals(order.getOrderStatus())) {
//		    throw new InvalidOrderStateException(
//		        "Payment verification not allowed for current order status"
//		    );
//		}
		//fetch details from razorpay
		com.razorpay.Payment razorpayment=fetchVerifiedPayment(request);
		
		//verify payment details from db and from razorpay
		validateRazorpayPayment(payment, razorpayment,request.getRazorpayPaymentId());
		
		//save vefified payments 
		payment.setRazorpayPaymentId(request.getRazorpayPaymentId());
		payment.setStatus(PaymentStatus.SUCCESS);
		payment.setUpdatedAt(LocalDateTime.now());
		
		Payment saved=paymentRepository.save(payment);
		
		//save event to db in same transaction
		paymentOutboxService.savePaymentSuccessEvent(saved);
		 
		
		return mapToPaymentResponse(saved);
		
	}
	//request after razorpay checkout to check whether it is valid
	public Payment verifyPaymentSignature(VerifyPaymentRequest request) throws RazorpayException {
		
		Payment payment=findPaymentByRazorpayOrderId(request.getRazorpayOrderId());
		
		boolean isvalid=razorpayService.verifyPaymentSignature(payment.getRazorpayOrderId(),request.getRazorpayPaymentId(),request.getRazorpaySignature());
		
		if(!isvalid) {
			throw new PaymentVerificationException("invalid Razorpay payment signature");
		}
		
		return payment;
	}
	
	//fetch the details from razorpay
	private com.razorpay.Payment fetchVerifiedPayment(VerifyPaymentRequest request) throws RazorpayException{
		
		return razorpayService.fetchRazorpayPayement(request.getRazorpayPaymentId());
	}
	
	 

	private void validateRazorpayPayment(Payment payment,com.razorpay.Payment razorpayment,String razorpayPaymentId) {
		
		//verfiy status
        RazorpayPaymentStatus status=RazorpayPaymentStatus.valueOf(razorpayment.get("status").toString().toUpperCase(Locale.ROOT));
		
		if(status!=RazorpayPaymentStatus.CAPTURED) {
			throw new PaymentVerificationException("payment is not captured , current status is : " + status);
		}
		
		//verify order id
        String razorpayOrderId =razorpayment.get("order_id");
		
		if(!payment.getRazorpayOrderId().equals(razorpayOrderId)) {
			throw new PaymentVerificationException("razorpay order id does not match");
		}
		
		//verify amount
		long expectedamount=payment.getAmount().multiply(BigDecimal.valueOf(100)).longValueExact();
		
		long actualamount=Long.parseLong(razorpayment.get("amount").toString());
		
		if(expectedamount!=actualamount) {
			throw new PaymentVerificationException("razorpy amount does not match");
		}
		
		
		//verify the currency
		String currency=razorpayment.get("currency");
		
		if(!payment.getCurrency().equals(currency)) {
			throw new PaymentVerificationException("currency does not match");
		}
		
		
		// Verify Razorpay Payment id
		String fetchedPaymentId = razorpayment.get("id");

		if (!razorpayPaymentId.equals(fetchedPaymentId)) {
		    throw new PaymentVerificationException(
		            "Razorpay payment ID does not match");
		}
		
	}
	
	//after success payment need to retrive data from db from razorpayOrderId
	private Payment findPaymentByRazorpayOrderId(String razorpayOrderId) {
		
		return paymentRepository.findByRazorpayOrderId(razorpayOrderId).orElseThrow(()->
		new PaymentNotFoundException("payment not found for this order " + razorpayOrderId));
	}
	
	@Transactional(rollbackFor = Exception.class)
	public PaymentResponse reconcilePayment(Long paymentId)
	        throws RazorpayException {

	    Payment payment = paymentRepository.findById(paymentId)
	            .orElseThrow(() ->
	                    new PaymentNotFoundException("payment not found"));

	    if (payment.getStatus() == PaymentStatus.SUCCESS ||
	            payment.getStatus() == PaymentStatus.REFUNDED) {

	        return mapToPaymentResponse(payment);
	    }

	    if (payment.getStatus() != PaymentStatus.CREATED &&
	            payment.getStatus() != PaymentStatus.PENDING) {

	        throw new PaymentVerificationException(
	                "Payment cannot be reconciled: " + payment.getStatus());
	    }

	    if (payment.getPaymentMethod() != PaymentMethod.RAZORPAY) {
	        throw new PaymentVerificationException(
	                "Only Razorpay payments can be reconciled");
	    }

	    Order razorpayOrder = razorpayService.fetchRazorpayOrder(
	            payment.getRazorpayOrderId());

	    validateRazorpayOrder(payment, razorpayOrder);

	    List<com.razorpay.Payment> razorpayPayments =
	            razorpayService.fetchPaymentsByRazorpayOrderId(
	                    payment.getRazorpayOrderId());

	    List<com.razorpay.Payment> capturedPayments =
	            razorpayPayments.stream()
	                    .filter(razorpayPayment ->
	                            "captured".equalsIgnoreCase(
	                                    razorpayPayment.get("status").toString()))
	                    .toList();

	    if (capturedPayments.size() > 1) {
	        throw new PaymentVerificationException(
	                "Multiple captured payments found. Manual reconciliation required");
	    }

	    if (!capturedPayments.isEmpty()) {

	        com.razorpay.Payment capturedPayment =
	                capturedPayments.get(0);

	        String razorpayPaymentId = capturedPayment.get("id");

	        if (razorpayPaymentId == null ||
	                razorpayPaymentId.isBlank()) {

	            throw new PaymentVerificationException(
	                    "Razorpay payment ID is missing");
	        }

	        long refundedAmount = Long.parseLong(
	                capturedPayment.get("amount_refunded").toString());

	        if (refundedAmount != 0) {
	            throw new PaymentVerificationException(
	                    "Payment has already been refunded or partially refunded");
	        }

	        validateRazorpayPayment(
	                payment,
	                capturedPayment,
	                razorpayPaymentId);

	        payment.setRazorpayPaymentId(razorpayPaymentId);
	        payment.setStatus(PaymentStatus.SUCCESS);
	        payment.setUpdatedAt(LocalDateTime.now());

	        Payment saved = paymentRepository.save(payment);

	        paymentOutboxService.savePaymentSuccessEvent(saved);

	        return mapToPaymentResponse(saved);
	    }

	    PaymentResponse response = mapToPaymentResponse(payment);

	    response.setRetryAllowed(
	            isPaymentRetryAllowed(
	                    payment,
	                    razorpayOrder,
	                    razorpayPayments));

	    return response;
	}
	
	private void validateRazorpayOrder(
	        Payment payment,
	        Order razorpayOrder) {

	    String razorpayOrderId = razorpayOrder.get("id");

	    if (!payment.getRazorpayOrderId().equals(razorpayOrderId)) {
	        throw new PaymentVerificationException(
	                "Razorpay order ID does not match");
	    }

	    long expectedAmount = payment.getAmount()
	            .multiply(BigDecimal.valueOf(100))
	            .longValueExact();

	    long actualAmount = Long.parseLong(
	            razorpayOrder.get("amount").toString());

	    if (expectedAmount != actualAmount) {
	        throw new PaymentVerificationException(
	                "Razorpay order amount does not match");
	    }

	    String currency = razorpayOrder.get("currency");

	    if (!payment.getCurrency().equals(currency)) {
	        throw new PaymentVerificationException(
	                "Razorpay order currency does not match");
	    }
	}
	
	private boolean isPaymentRetryAllowed(
	        Payment payment,
	        Order razorpayOrder,
	        List<com.razorpay.Payment> razorpayPayments) {

	    if (payment.getRazorpayPaymentId() != null) {
	        return false;
	    }

	    String razorpayOrderStatus =
	            razorpayOrder.get("status");

	    if (!"created".equalsIgnoreCase(razorpayOrderStatus) &&
	            !"attempted".equalsIgnoreCase(razorpayOrderStatus)) {

	        return false;
	    }

	    long expectedAmount = payment.getAmount()
	            .multiply(BigDecimal.valueOf(100))
	            .longValueExact();

	    long amountPaid = Long.parseLong(
	            razorpayOrder.get("amount_paid").toString());

	    long amountDue = Long.parseLong(
	            razorpayOrder.get("amount_due").toString());

	    if (amountPaid != 0 || amountDue != expectedAmount) {
	        return false;
	    }

	    long attempts = Long.parseLong(
	            razorpayOrder.get("attempts").toString());

	    if (attempts != razorpayPayments.size()) {
	        return false;
	    }

	    for (com.razorpay.Payment razorpayPayment : razorpayPayments) {

	        String status = razorpayPayment.get("status");
	        String orderId = razorpayPayment.get("order_id");

	        if (!payment.getRazorpayOrderId().equals(orderId)) {
	            return false;
	        }

	        if (!"failed".equalsIgnoreCase(status)) {
	            return false;
	        }
	    }

	    OrderResponse order =
	            orderClient.getOrderById(payment.getOrderId());

	    if (order == null ||
	            !"PENDING".equals(order.getOrderStatus()) ||
	            !payment.getOrderId().equals(order.getOrderId()) ||
	            !payment.getUserId().equals(order.getUserId()) ||
	            order.getTotalAmount() == null ||
	            payment.getAmount().compareTo(order.getTotalAmount()) != 0) {

	        return false;
	    }

	    return true;
	}
	
	@Transactional(readOnly = true)
	public List<PaymentResponse> getAllPayments() {

	    return paymentRepository
	            .findAllByOrderByCreatedAtDesc()
	            .stream()
	            .map(this::mapToPaymentResponse)
	            .toList();
	}
	
	private CreatePaymentResponse mapToCreatePaymentResponse(Payment saved) {
		 
		
		CreatePaymentResponse response=new  CreatePaymentResponse();
		
		response.setOrderId(saved.getOrderId());
		response.setRazorpayOrderId(saved.getRazorpayOrderId());
		response.setPaymentId(saved.getId());
		response.setCurrency(saved.getCurrency());
		response.setPaymentMethod(saved.getPaymentMethod());
		response.setStatus(saved.getStatus());
		response.setAmount(saved.getAmount());
		response.setRazorpayKeyId(razorpayKeyId);
		
		return response;
	}

	private PaymentResponse mapToPaymentResponse(Payment payment) {
		 
		PaymentResponse response=new PaymentResponse();
		
		response.setId(payment.getId());
		response.setPaymentMethod(payment.getPaymentMethod());
		response.setRazorpayOrderId(payment.getRazorpayOrderId());
		response.setRazorpayKeyId(razorpayKeyId);
		response.setOrderId(payment.getOrderId());
		response.setRazorpayPaymentId(payment.getRazorpayPaymentId());
		response.setUserId(payment.getUserId());
		response.setAmount(payment.getAmount());
		response.setCurrency(payment.getCurrency());
		response.setStatus(payment.getStatus());
		response.setCreatedAt(payment.getCreatedAt());
		response.setUpdatedAt(payment.getUpdatedAt());
		 
		
		return response;
	}
	
}

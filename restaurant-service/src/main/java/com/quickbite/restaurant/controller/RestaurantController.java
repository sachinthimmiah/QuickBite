package com.quickbite.restaurant.controller;

 
import org.springframework.http.MediaType;
import java.io.IOException;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.security.GatewayIdentityFilter;
import com.quickbite.restaurant.security.RestaurantAuthorizationService;
import com.quickbite.restaurant.service.RestaurantService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/restaurants")
public class RestaurantController {

	
	private final RestaurantService restaurantService;
	
	private final RestaurantAuthorizationService authorizationService;

	public RestaurantController(RestaurantService restaurantService,RestaurantAuthorizationService authorizationService) {
	 
		this.restaurantService = restaurantService;
		this.authorizationService=authorizationService;
	}
	
	@GetMapping("/health")
	public String healthcheck() {
		return "running resturnatservice";
	}
	
	@PostMapping("/create")
	public ResponseEntity<Restaurant> createRestaurant(@Valid @RequestBody Restaurant restaurant,HttpServletRequest  request) {


       String email=(String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);
		
		Long ownderId=authorizationService.requireRestaurantCreator(email);
		
		
		Restaurant rest=restaurantService.createRestaurant(restaurant,ownderId);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(rest);
		
		
	}
	
	@GetMapping
	public ResponseEntity<List<Restaurant>> getAllRestaurants(){
	  return ResponseEntity.ok(restaurantService.getAllRestaurant());
	}
	

	
	@GetMapping("/{id}")
	public ResponseEntity<Restaurant> findRestaurantByid(@PathVariable Long id) {
		return ResponseEntity.ok(restaurantService.findById(id));
	}
	
	@DeleteMapping("/{id}")
	public void deleteRestaurantByid(@PathVariable Long id,HttpServletRequest request) {
		
		String email = (String) request.getAttribute(
		        GatewayIdentityFilter.VERIFIED_EMAIL);

		authorizationService.requireRestaurantAccess(email, id);
		
		restaurantService.deleteRestaurant(id);
		
	}
	
	@PutMapping("/{id}")
	public ResponseEntity<Restaurant> UpdateRestaurant(@PathVariable Long id,@Valid @RequestBody Restaurant restaurant,HttpServletRequest request) {
		
		String email = (String) request.getAttribute(
		        GatewayIdentityFilter.VERIFIED_EMAIL);

		authorizationService.requireRestaurantAccess(email, id);
		return ResponseEntity.ok(restaurantService.updateRestaurant(id, restaurant));
	}
	
	@GetMapping("/category/{category}")
	public ResponseEntity<List<Restaurant>> findRestaurantsByCategory(@PathVariable String category){
		return ResponseEntity.ok(restaurantService.findByCategory(category));
	}
	
	@GetMapping("/search")
	public ResponseEntity<List<Restaurant>> findRestaurantsByName(@RequestParam String name){
		return ResponseEntity.ok(restaurantService.findByName(name));
	}
	
	@GetMapping("/availability")
	public ResponseEntity<List<Restaurant>> findRestaurantsByAvailability(@RequestParam boolean available){
		return ResponseEntity.ok(restaurantService.findByAvailability(available));
	}
	
	@GetMapping("/page")
	public ResponseEntity<Page<Restaurant>> getRestaurantsWithPagination(@RequestParam(defaultValue = "0") int page,
	@RequestParam(defaultValue = "10")int size,
	@RequestParam(defaultValue = "id") String sortBy,
	@RequestParam(defaultValue = "asc") String direction
			){
		
		Sort sort=direction.equalsIgnoreCase("desc")?Sort.by(sortBy).descending():
			Sort.by(sortBy).ascending();
		
		Pageable pageable=PageRequest.of(page, size,sort);
		return ResponseEntity.ok(restaurantService.getRestaurantsWithPagination(pageable));
	}
	
	
	@GetMapping("/filter")
	public ResponseEntity<Page<Restaurant>> filterRestaurants(@RequestParam boolean available,
			@RequestParam String category,
			@RequestParam(defaultValue = "0") int page,
	@RequestParam(defaultValue = "5")int size,
	@RequestParam(defaultValue = "id") String sortBy,
	@RequestParam(defaultValue = "asc") String direction
			){
		
		Sort sort=direction.equalsIgnoreCase("desc")?Sort.by(sortBy).descending():
			Sort.by(sortBy).ascending();
		
		Pageable pageable=PageRequest.of(page, size,sort);
		return ResponseEntity.ok(restaurantService.findByAvailabilityAndCategory(available,category,pageable));
	}
	
	@GetMapping("/food-type/{foodType}")
	public ResponseEntity<List<Restaurant>> getRestaurantsByFoodType(
	        @PathVariable FoodType foodType) {
	    return ResponseEntity.ok(restaurantService.findByFoodType(foodType));
	}
	
	
	@PostMapping(value = "/{id}/image",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Restaurant> uploadRestaurantImage(@PathVariable Long id,@RequestPart("file") MultipartFile file,HttpServletRequest request) throws IOException{
		
		String email=(String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);
		
		authorizationService.requireRestaurantAccess(email, id);
		
		return ResponseEntity.ok(restaurantService.uploadRestaurantImage(id, file));
		
	}
	
	
	
	
	@PutMapping(value = "/{id}/image",consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<Restaurant> replaceRestaurantImage(@PathVariable Long id,@RequestPart("file") MultipartFile file,HttpServletRequest request ) throws IOException{
		
        String email=(String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);
		
		authorizationService.requireRestaurantAccess(email, id);
		
		Restaurant restaurant=restaurantService.uploadRestaurantImage(id, file);
		
		return ResponseEntity.ok(restaurant);
		
	}
	
	 @DeleteMapping("/{id}/image")
	 public ResponseEntity<Void> deleteRestaurantImage(@PathVariable Long id,HttpServletRequest request) {
		 
		   String email=(String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);
			
			authorizationService.requireRestaurantAccess(email, id);

       restaurantService.deleteRestaurantImage(id);

       return ResponseEntity.noContent().build();
	    }
	 
	 
	  @GetMapping("/{id}/image-url")
	  public ResponseEntity<String> getRestaurantImageUrl(@PathVariable Long id) {

	        String imageUrl =restaurantService.getRestaurantImageUrl(id);

	        if (imageUrl == null) {
	            return ResponseEntity.noContent().build();
	        }

	        return ResponseEntity.ok(imageUrl);
	    }
	  
	  @GetMapping("/browse")
	  public ResponseEntity<Page<Restaurant>> browseRestaurants(
	          @RequestParam(required = false) String name,
	          @RequestParam(required = false) FoodType foodType,
	          @RequestParam(required = false) String category,
	          @RequestParam(defaultValue = "0") int page,
	          @RequestParam(defaultValue = "8") int size) {

	      if (page < 0 || size < 1 || size > 50) {
	          return ResponseEntity.badRequest().build();
	      }

	      Pageable pageable = PageRequest.of(
	              page, size, Sort.by("id").ascending());

	      return ResponseEntity.ok(
	              restaurantService.findRestaurantsWithFilters(
	                      name, foodType, category, pageable));
	  }
	
	 
	
	
}

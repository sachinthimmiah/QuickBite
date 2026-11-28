package com.quickbite.restaurant.service;

 
import java.io.IOException;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.exception.RestaurantNotFoundException;
import com.quickbite.restaurant.repository.RestaurantRepository;

@Service
public class RestaurantService {
	
	private RestaurantRepository repository;
	
	private final SupabaseStorageService storageService;

	public RestaurantService(RestaurantRepository repository,
			SupabaseStorageService storageService) {
		super();
		this.repository = repository;
		this.storageService=storageService;
	}
	
	public Restaurant createRestaurant(Restaurant restaurant,Long ownerId) {
		restaurant.setId(null);
		
		restaurant.setOwnerId(ownerId);
		return repository.save(restaurant);
	}
	
	public List<Restaurant> getAllRestaurant(){
		return repository.findAll();
	}
	
	public Restaurant findById(Long id) {
		return repository.findById(id).orElseThrow(()->
		new RestaurantNotFoundException("restaurant not available " + id)
				);
	}
	
	public Restaurant updateRestaurant(Long id, Restaurant restaurant) {

	    Restaurant getexisting = findById(id);

	    getexisting.setAddress(restaurant.getAddress());
	    getexisting.setDiscription(restaurant.getDiscription());
	    getexisting.setName(restaurant.getName());
	    getexisting.setAvailable(restaurant.isAvailable());
	    getexisting.setFoodType(restaurant.getFoodType());
	    getexisting.setCategory(restaurant.getCategory());

	    return repository.save(getexisting);
	}
	
	public void deleteRestaurant(Long id) {
		Restaurant restaurant=findById(id);
		
		 repository.delete(restaurant);
	}
	
	public List<Restaurant> findByCategory(String category) {
		return repository.findByCategoryIgnoreCase(category);
	}
	
	public List<Restaurant> findByName(String category) {
		return repository.findByNameContainingIgnoreCase(category);
	}
	
	public List<Restaurant> findByAvailability(boolean available) {
		return repository.findByAvailable(available);
	}
//pageable contains requested page number and page size
	//offset skip the 
	//offset = page * size 
	//suppose page =1 and size =5;
	
	//offset = 5 skip 5 fetch next 5 records
	public Page<Restaurant> getRestaurantsWithPagination(Pageable pageable){
		return repository.findAll(pageable);
	}
	
	public Page<Restaurant> findByAvailabilityAndCategory(boolean available,String category,
			Pageable pageable){
		
		return repository.findByAvailableAndCategoryContainingIgnoreCase(available, category, pageable);
	}
	 
	public List<Restaurant> findByFoodType(FoodType foodType){
		return repository.findByFoodType(foodType);
	}
	
	public Page<Restaurant> findRestaurantsWithFilters(
	        String name,
	        FoodType foodType,
	        String category,
	        Pageable pageable) {

	    name = (name == null || name.isBlank())
	            ? null : name.trim();

	    category = (category == null || category.isBlank())
	            ? null : category.trim();

	    return repository.findRestaurantsWithFilters(
	            name, foodType, category, pageable);
	}
	
	public Restaurant uploadRestaurantImage(Long restaurantId,MultipartFile file) throws IOException {
		
		Restaurant restaurant=findById(restaurantId);
		
		String oldPath=restaurant.getImageObjectPath();
		
		String newpath=storageService.uploadImage(file,"restaurants/" + restaurantId);
		
		
		try {
			
			restaurant.setImageObjectPath(newpath);
			
			Restaurant saved=repository.save(restaurant);
			
			if(oldPath !=null && !oldPath.isBlank()) {
				try {
					storageService.deleteImage(oldPath);
				}catch (Exception e) {
					 
				}
			}
			
			return saved;
		}catch (Exception ex) {
			 try {
				 
				 storageService.deleteImage(newpath);
			 }catch (Exception e) {
				 e.addSuppressed(ex);
			}
			 throw ex;
		}
		
	}
	
	
	public void deleteRestaurantImage(Long restaurantId) {
		
		Restaurant restaurant=findById(restaurantId);
		
		String oldPath=restaurant.getImageObjectPath();
		
		restaurant.setImageObjectPath(null);
		
		repository.save(restaurant);
		
		if(oldPath !=null && !oldPath.isBlank()) {
			try {
				storageService.deleteImage(oldPath);
			}catch (Exception e) {
				 
			}
		}
		
		
	}
	
	public String getRestaurantImageUrl(Long restaurantId) {
		Restaurant restaurant=findById(restaurantId);
		
		return storageService.getSignedUrl(restaurant.getImageObjectPath());
		
		
		
	}
	
	
}

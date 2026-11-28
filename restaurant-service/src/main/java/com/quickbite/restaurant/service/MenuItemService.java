package com.quickbite.restaurant.service;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.quickbite.restaurant.dto.MenuItemRequest;
import com.quickbite.restaurant.dto.MenuItemResponse;
import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.MenuItem;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.exception.MenuItemNotFoundException;
import com.quickbite.restaurant.exception.RestaurantNotFoundException;
import com.quickbite.restaurant.repository.MenuItemRepository;
import com.quickbite.restaurant.repository.RestaurantRepository;

@Service
public class MenuItemService {

	private MenuItemRepository itemRepository;
	private RestaurantRepository restaurantRepository;
	
	private final SupabaseStorageService storageService;

	public MenuItemService(MenuItemRepository itemRepository,
			RestaurantRepository restaurantRepository,
			SupabaseStorageService storageService) {
		super();
		this.itemRepository = itemRepository;
		this.restaurantRepository=restaurantRepository;
		this.storageService=storageService;
	}
	
	
	public MenuItemResponse createMenuItem(Long restaurantid,MenuItemRequest menuItem) {
		
		Restaurant restaurant=restaurantRepository.findById(restaurantid)
				.orElseThrow(()-> new RestaurantNotFoundException("restaurant not found with id: " + restaurantid));
		
		MenuItem item=new MenuItem();
		
		item.setFoodType(menuItem.getFoodType());
		item.setName(menuItem.getName());
		
		item.setAvailable(menuItem.isAvailable());
		item.setPrice(menuItem.getPrice());
		item.setRestaurant(restaurant);
		
		MenuItem saveditem=itemRepository.save(item);
		
		return ConvertToResponse(saveditem);
	}
	
	public List<MenuItemResponse> getMenuItemsByRestaurant(Long id){
		return itemRepository.findByRestaurantId(id).stream().map(this::ConvertToResponse).toList();
	}
	
	public List<MenuItemResponse> getAvailableItems(Long id){
		return itemRepository.findByRestaurantIdAndAvailable(id,true).stream().map(this::ConvertToResponse).toList();
	}
	
	public MenuItemResponse UpdateMenuItem(Long id,MenuItemRequest item) {
		
		MenuItem menuItem=itemRepository.findById(id)
				.orElseThrow(()-> new MenuItemNotFoundException("item not found with id :" + id));
		
		menuItem.setName(item.getName());
		menuItem.setPrice(item.getPrice());
		menuItem.setAvailable(item.isAvailable());
		menuItem.setFoodType(item.getFoodType());
		
		MenuItem updateddata=itemRepository.save(menuItem);
		
		return ConvertToResponse(updateddata);
		
	}
	
	public void DeleteMenuItem(Long id) {
		
		MenuItem menuItem=itemRepository.findById(id)
				.orElseThrow(()-> new MenuItemNotFoundException("item not found with id :" + id));
		
		itemRepository.delete(menuItem);
		
		
	}
	
	
//	public Page<MenuItemResponse> searchAvailableMenuItems(boolean available,String name,
//			Pageable pageable){
//		
//		return itemRepository.findByNameContainingIgnoreCaseAndAvailable(name, available, pageable).map(this::ConvertToResponse);
//	}
	
	public List<MenuItemResponse> SearchMenuItems(String name) {
		
		return itemRepository.findByNameContainingIgnoreCase(name).stream().map(this::ConvertToResponse).toList();
	}
	
	
     public List<MenuItemResponse> getAvailableMenuItemsByFoodType(FoodType foodtype) {
		
		return itemRepository.findByFoodTypeAndAvailable(foodtype,true).stream().map(this::ConvertToResponse).toList();
	}
	

     public List<MenuItemResponse> getAvailableItemsByRestaurantAndFoodType(Long restaurantId,FoodType foodtype) {
	
    	return itemRepository.findByRestaurantIdAndFoodTypeAndAvailable(restaurantId,foodtype,true).stream().map(this::ConvertToResponse).toList();
     }

     public List<MenuItemResponse> getMenuItemsByPriceRange(BigDecimal min,BigDecimal max) {
	
	
	  if (min.compareTo(max) > 0) {
	        throw new IllegalArgumentException(
	                "Minimum price cannot be greater than maximum price");
	    }
	  return itemRepository.findByPriceBetween(min, max).stream().map(this::ConvertToResponse).toList();
}

     
     
     public MenuItemResponse uploadMenuItemImage(Long menuItemId,MultipartFile file) throws IOException {
    	 
    	 MenuItem item=itemRepository.findById(menuItemId).orElseThrow(() -> new MenuItemNotFoundException("menu item not found"));
    	 
    	 String oldPath=item.getImageObjectPath();
    	 
    	 String newpath=storageService.uploadImage(file,"menu-items/" + menuItemId);
    	 
    	 
    	 try {
 			
 			item.setImageObjectPath(newpath);
 			
 			MenuItem saved=itemRepository.save(item);
 			
 			if(oldPath !=null && !oldPath.isBlank()) {
 				try {
 					storageService.deleteImage(oldPath);
 				}catch (Exception e) {
 					 
 				}
 			}
 			
 			return ConvertToResponse(item);
 		}catch (Exception ex) {
 			 try {
 				 
 				 storageService.deleteImage(newpath);
 			 }catch (Exception e) {
 				 e.addSuppressed(ex);
 			}
 			 throw ex;
 		}
     }
     
     public Long getRestaurantIdByMenuItemId(Long menuItemId) {

    	    MenuItem item = itemRepository.findById(menuItemId)
    	            .orElseThrow(() -> new MenuItemNotFoundException(
    	                    "menu item not found with id: " + menuItemId));

    	    return item.getRestaurant().getId();
    	}
     
     public void deleteMenuItemImage(Long menuItemId) {
    	 
    	 MenuItem item=itemRepository.findById(menuItemId).orElseThrow(()-> new MenuItemNotFoundException("menu item not found"));
    	 
    	 
    		String oldPath=item.getImageObjectPath();
    		
    		item.setImageObjectPath(null);
    		
    		itemRepository.save(item);
    		
    		if(oldPath !=null && !oldPath.isBlank()) {
    			try {
    				storageService.deleteImage(oldPath);
    			}catch (Exception e) {
    				 
    			}
    		}
     }
     
     public String getMenuItemImageUrl(Long menuItemId) {
    	 
    	 MenuItem item=itemRepository.findById(menuItemId).orElseThrow(()-> new MenuItemNotFoundException("menu item not found"));
    	 
    	 return storageService.getSignedUrl(item.getImageObjectPath());
     }



	public MenuItemResponse ConvertToResponse(MenuItem item) {
		MenuItemResponse itemResponse=new MenuItemResponse();
		
		
		itemResponse.setAvailable(item.isAvailable());
		itemResponse.setId(item.getId());
		itemResponse.setName(item.getName());
		itemResponse.setPrice(item.getPrice());
		itemResponse.setFoodType(item.getFoodType());
		itemResponse.setRestaurantId(item.getRestaurant().getId());
		
		itemResponse.setImageUrl(storageService.getSignedUrl(item.getImageObjectPath()));
		
		return itemResponse;
		
		
	}
}

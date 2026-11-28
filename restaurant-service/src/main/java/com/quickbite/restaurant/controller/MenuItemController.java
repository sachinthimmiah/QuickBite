package com.quickbite.restaurant.controller;

import java.io.IOException;
import java.math.BigDecimal;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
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
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import com.quickbite.restaurant.dto.MenuItemRequest;
import com.quickbite.restaurant.dto.MenuItemResponse;
import com.quickbite.restaurant.entity.FoodType;
import com.quickbite.restaurant.entity.Restaurant;
import com.quickbite.restaurant.security.GatewayIdentityFilter;
import com.quickbite.restaurant.security.RestaurantAuthorizationService;
import com.quickbite.restaurant.service.MenuItemService;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/menu-items")
public class MenuItemController {

	
	private MenuItemService menuItemService;
	
	private RestaurantAuthorizationService authorizationService;

	public MenuItemController(MenuItemService menuItemService,RestaurantAuthorizationService authorizationService) {
		super();
		this.menuItemService = menuItemService;
		this.authorizationService=authorizationService;
	}
	
	
	@PostMapping("/restaurant/{restaurant_id}")
	public ResponseEntity<MenuItemResponse>  createMenuItems(@PathVariable("restaurant_id") Long restaurantid,@Valid @RequestBody MenuItemRequest item,HttpServletRequest request) {
		
		String email = (String) request.getAttribute(
		        GatewayIdentityFilter.VERIFIED_EMAIL);

		authorizationService.requireRestaurantAccess(email, restaurantid);
		
		MenuItemResponse itemResponse=menuItemService.createMenuItem(restaurantid, item);
		
		return ResponseEntity.status(HttpStatus.CREATED).body(itemResponse);
	}
	
	@GetMapping("/restaurant/{restaurant_id}")
	public ResponseEntity<List<MenuItemResponse>> getMenuItemsByRestaurant(@PathVariable("restaurant_id") Long restaurantid){
		
		return ResponseEntity.ok(menuItemService.getMenuItemsByRestaurant(restaurantid));
	}
	
	@GetMapping("/restaurant/{restaurant_id}/available")
	public ResponseEntity<List<MenuItemResponse>> getAvailableMenuItems(@PathVariable("restaurant_id") Long restaurantid){
		return ResponseEntity.ok(menuItemService.getAvailableItems(restaurantid));
	}
	
	@PutMapping("/{id}")
	public ResponseEntity<MenuItemResponse> UpdateMenuItems(
	        @PathVariable("id") Long id,
	        @Valid @RequestBody MenuItemRequest item,
	        HttpServletRequest request) {

	    String email = (String) request.getAttribute(
	            GatewayIdentityFilter.VERIFIED_EMAIL);

	    Long restaurantId =
	            menuItemService.getRestaurantIdByMenuItemId(id);

	    authorizationService.requireRestaurantAccess(
	            email, restaurantId);

	    return ResponseEntity.ok(
	            menuItemService.UpdateMenuItem(id, item));
	}
	
	@DeleteMapping("/{id}")
	@ResponseStatus(HttpStatus.NO_CONTENT)
	public void DeleteMenuItems(@PathVariable("id") Long id,HttpServletRequest request) {
		
		String email = (String) request.getAttribute(
		        GatewayIdentityFilter.VERIFIED_EMAIL);

		Long restaurantId = menuItemService.getRestaurantIdByMenuItemId(id);

		authorizationService.requireRestaurantAccess(email, restaurantId);
		
	menuItemService.DeleteMenuItem(id);
	}
	
	@GetMapping("/search")
	public ResponseEntity<List<MenuItemResponse>> SearchMenuItems(@RequestParam("name") String name){
		return ResponseEntity.ok(menuItemService.SearchMenuItems(name));
	}
	
	@GetMapping("/food-type/{foodType}")
	public ResponseEntity<List<MenuItemResponse>> getAvailableItemsByFoodType(@PathVariable("foodType") FoodType foodType){
		return ResponseEntity.ok(menuItemService.getAvailableMenuItemsByFoodType(foodType));
	}
	
	@GetMapping("/restaurant/{restaurant_id}/food-type/{foodType}")
	public ResponseEntity<List<MenuItemResponse>> getAvailableItemsByRestaurantAndFoodType(@PathVariable("restaurant_id") Long id,@PathVariable("foodType") FoodType foodType){
		return ResponseEntity.ok(menuItemService.getAvailableItemsByRestaurantAndFoodType(id, foodType));
	}
	
	@GetMapping("/price-range")
	public ResponseEntity<List<MenuItemResponse>> getMenuItemsByPriceRange(
	        @RequestParam BigDecimal minPrice,
	        @RequestParam BigDecimal maxPrice) {

	    return ResponseEntity.ok(menuItemService.getMenuItemsByPriceRange(minPrice, maxPrice));
	}
	

	@PostMapping(value = "/{id}/image",consumes =MediaType.MULTIPART_FORM_DATA_VALUE)
	public ResponseEntity<MenuItemResponse> uploadMenuItemImage(@PathVariable Long id,@RequestPart("file") MultipartFile file,HttpServletRequest request) throws IOException{
		
		
		 String email = (String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);

		 Long restaurantId = menuItemService.getRestaurantIdByMenuItemId(id);

	     authorizationService.requireRestaurantAccess(email, restaurantId);
		
		MenuItemResponse itemResponse=menuItemService.uploadMenuItemImage(id, file);
		
		return ResponseEntity.ok(itemResponse);
		
	}
	
	
	
	
	@PutMapping(value = "/{id}/image",consumes ="multipart/form-data")
	public ResponseEntity<MenuItemResponse> replaceMenuItemImage(@PathVariable Long id,@RequestPart("file") MultipartFile file,HttpServletRequest request) throws IOException{
		
		
		String email = (String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);

	    Long restaurantId = menuItemService.getRestaurantIdByMenuItemId(id);

	    authorizationService.requireRestaurantAccess(email, restaurantId);
            MenuItemResponse itemResponse=menuItemService.uploadMenuItemImage(id, file);
		
		return ResponseEntity.ok(itemResponse);
		
	}
	
	 @DeleteMapping("/{id}/image")
	 public ResponseEntity<Void> deleteMenuItemImage(@PathVariable Long id,HttpServletRequest request) {
		 String email = (String) request.getAttribute(GatewayIdentityFilter.VERIFIED_EMAIL);

		 Long restaurantId = menuItemService.getRestaurantIdByMenuItemId(id);

	     authorizationService.requireRestaurantAccess(email, restaurantId);

        menuItemService.deleteMenuItemImage(id);

       return ResponseEntity.noContent().build();
	    }
	 
	 
	  @GetMapping("/{id}/image-url")
	  public ResponseEntity<String> getRestaurantImageUrl(@PathVariable Long id) {

	        String imageUrl =menuItemService.getMenuItemImageUrl(id);

	        if (imageUrl == null) {
	            return ResponseEntity.noContent().build();
	        }

	        return ResponseEntity.ok(imageUrl);
	    }
	
	
}

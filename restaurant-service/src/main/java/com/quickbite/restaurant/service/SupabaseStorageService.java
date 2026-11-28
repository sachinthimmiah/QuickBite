package com.quickbite.restaurant.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.multipart.MultipartFile;

import com.quickbite.restaurant.exception.FilenotFoundException;

@Service
public class SupabaseStorageService {

	
	private static final long MAX_FILE_SIZE = 5L * 1024 * 1024;
	
	private static final int URL_EXPIRY = 900;
	
	
	private final RestClient restClient;
	
	
	private final String supabaseUrl;
	
	private final String bucket;

	public SupabaseStorageService(@Value("${supabase.url}") String supabaseUrl,@Value("${supabase.secret-key}") String secretKey,@Value("${supabase.bucket}") String bucket) {
		super();
		 
		this.supabaseUrl = supabaseUrl.replaceAll("/+$","");
		this.bucket = bucket;
		
		this.restClient =RestClient.builder().baseUrl(this.supabaseUrl + "/storage/v1").defaultHeader("apikey", secretKey).defaultHeader("Authorization","Bearer " + secretKey).build();
	}
	
	
	public String uploadImage(MultipartFile file,String folder) throws IOException {
		
		
		if(file==null || file.isEmpty()) {
			throw new FilenotFoundException("file not found");
		}
		
		if(file.getSize() > MAX_FILE_SIZE) {
			throw new IllegalStateException("file size cannot exceed 5 mb");
		}
		
		String contentType =file.getContentType();
		
		String extension;
		
		if("image/jpeg".equals(contentType)) {
			extension="jpg";
			
		}else if("image/png".equals(contentType)) {
			extension="png";
		
	}else if ("image/webp".equals(contentType)) {
		extension="webp";
	}else {
		
		throw new IllegalStateException("only jpg ,png and webp allowed");
	}
		
		byte[] imagebyte=file.getBytes();
		
		  if (!hasValidSignature(imagebyte, contentType)) {
	            throw new IllegalArgumentException(
	                    "Invalid image content");
	        }
		
		String objectPath = folder  + "/" + UUID.randomUUID() + "." + extension;
		
		restClient.post().uri("/object/{bucket}/{path}",bucket,objectPath).contentType(MediaType.parseMediaType(contentType)).body(imagebyte).retrieve().toBodilessEntity();
		
		
		return objectPath;
	
		
}

	 // Basic image file-signature validation
    private boolean hasValidSignature(
            byte[] bytes,
            String contentType) {

        if ("image/jpeg".equals(contentType)) {
            return bytes.length >= 3
                    && (bytes[0] & 0xFF) == 0xFF
                    && (bytes[1] & 0xFF) == 0xD8
                    && (bytes[2] & 0xFF) == 0xFF;
        }

        if ("image/png".equals(contentType)) {
            byte[] signature = {
                    (byte) 137, 80, 78, 71, 13, 10, 26, 10
            };

            if (bytes.length < signature.length) {
                return false;
            }

            for (int i = 0; i < signature.length; i++) {
                if (bytes[i] != signature[i]) {
                    return false;
                }
            }

            return true;
        }

        if ("image/webp".equals(contentType)) {
            return bytes.length >= 12
                    && matches(bytes, 0, "RIFF")
                    && matches(bytes, 8, "WEBP");
        }

        return false;
    }

    private boolean matches(
            byte[] bytes,
            int offset,
            String expected) {

        byte[] expectedBytes =
                expected.getBytes(StandardCharsets.US_ASCII);

        if (bytes.length < offset + expectedBytes.length) {
            return false;
        }

        for (int i = 0; i < expectedBytes.length; i++) {
            if (bytes[offset + i] != expectedBytes[i]) {
                return false;
            }
        }

        return true;
    }

    // Generate a signed image URL valid for 15 minutes
    public String getSignedUrl(String objectPath) {

        if (objectPath == null || objectPath.isBlank()) {
            return null;
        }

        Map<?, ?> response = restClient.post()
                .uri(uriBuilder -> uriBuilder
                        .pathSegment("object", "sign", bucket)
                        .path("/" + objectPath)
                        .build())
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("expiresIn", URL_EXPIRY))
                .retrieve()
                .body(Map.class);

        if (response == null ||
                response.get("signedURL") == null) {
            throw new IllegalStateException(
                    "Supabase did not return a signed URL");
        }

        String signedPath =
                response.get("signedURL").toString();

        if (signedPath.startsWith("https://")) {
            return signedPath;
        }

        if (signedPath.startsWith("/storage/v1/")) {
            return supabaseUrl + signedPath;
        }

        if (signedPath.startsWith("/")) {
            return supabaseUrl + "/storage/v1" + signedPath;
        }

        return supabaseUrl + "/storage/v1/" + signedPath;
    }

    // Delete image from Supabase Storage
    public void deleteImage(String objectPath) {

        if (objectPath == null || objectPath.isBlank()) {
            return;
        }

        restClient.delete()
                .uri(uriBuilder -> uriBuilder
                        .pathSegment("object", bucket)
                        .path("/" + objectPath)
                        .build())
                .retrieve()
                .toBodilessEntity();
    }
}
package com.healthycare.projectweb4.config;

import com.cloudinary.Cloudinary;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.HashMap;
import java.util.Map;

@Configuration
public class CloudinaryConfig {
    @Bean
    public Cloudinary cloudinary(){
        Map<String, String> config = new HashMap<>();
        config.put("cloud_name", "dfvlb0kdp");
        config.put("api_key", "589266755785369");
        config.put("api_secret", "rKq7MZwFLys4k5-TLiHNgD-5N6s");
        return new Cloudinary(config);
    }
}

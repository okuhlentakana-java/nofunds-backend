package com.nofunds.backend.controller;

import com.nofunds.backend.dto.AdvertEnquiryDto;
import com.nofunds.backend.model.AdvertEnquiry;
import com.nofunds.backend.service.AdvertEnquiryService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/adverts")
public class AdvertEnquiryController {

    @Autowired
    private AdvertEnquiryService advertEnquiryService;

    @PostMapping("/enquiry")
    public ResponseEntity<Map<String, Object>> submitEnquiry(
            @RequestBody AdvertEnquiryDto dto) {

        AdvertEnquiry saved = advertEnquiryService.save(dto);
        return ResponseEntity.ok(Map.of(
                "id",      saved.getId(),
                "status",  saved.getStatus(),
                "message", "Enquiry received"
        ));
    }
}
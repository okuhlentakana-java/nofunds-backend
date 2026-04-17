package com.nofunds.backend.service;

import com.nofunds.backend.dto.AdvertEnquiryDto;
import com.nofunds.backend.model.AdvertEnquiry;
import com.nofunds.backend.repository.AdvertEnquiryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class AdvertEnquiryService {

    @Autowired
    private AdvertEnquiryRepository repository;

    public AdvertEnquiry save(AdvertEnquiryDto dto) {
        AdvertEnquiry enquiry = new AdvertEnquiry(
                dto.getFullName(),
                dto.getCompanyName(),
                dto.getEmail(),
                dto.getPhone(),
                dto.getCampaign()
        );
        return repository.save(enquiry);
    }
}
package com.nofunds.backend.repository;

import com.nofunds.backend.model.AdvertEnquiry;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AdvertEnquiryRepository extends JpaRepository<AdvertEnquiry, Long> {
    List<AdvertEnquiry> findByStatus(String status);
    List<AdvertEnquiry> findByEmail(String email);
}
package com.duoc.aquasample_api.repository;

import com.duoc.aquasample_api.model.Sesion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface SesionRepository extends JpaRepository<Sesion, String> {
}

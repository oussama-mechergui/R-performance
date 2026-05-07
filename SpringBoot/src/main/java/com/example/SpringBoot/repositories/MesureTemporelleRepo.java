package com.example.SpringBoot.repositories;

import com.example.SpringBoot.entities.MesureTemporelle;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

import java.util.Date;
import java.util.List;
import java.util.Optional;

public interface MesureTemporelleRepo extends MongoRepository<MesureTemporelle, String> {

    List<MesureTemporelle> findByDashboard_IdDashboard(String dashboardId);

    List<MesureTemporelle> findByTypeMesure(String typeMesure);

    List<MesureTemporelle> findByDateMesureBetween(Date startDate, Date endDate);

    List<MesureTemporelle> findByDashboard_IdDashboardAndTypeMesure(String dashboardId, String typeMesure);

    List<MesureTemporelle> findByPoidsGreaterThan(Double poids);

    List<MesureTemporelle> findByImcGreaterThan(Double imc);

    List<MesureTemporelle> findByPourcentageMGGreaterThan(Double pourcentageMG);

    Optional<MesureTemporelle> findFirstByDashboard_IdDashboardOrderByDateMesureDesc(String dashboardId);

    Optional<MesureTemporelle> findFirstByDashboard_IdDashboardAndTypeMesureOrderByDateMesureDesc(String dashboardId, String typeMesure);

    @Query("{ 'donneesSpecifiques.?0': ?1 }")
    List<MesureTemporelle> findByDonneeSpecifique(String cle, Object valeur);

    Long countByDashboard_IdDashboard(String dashboardId);

    void deleteByDashboard_IdDashboard(String dashboardId);
}
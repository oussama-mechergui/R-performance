package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.MesureTemporelle;
import com.example.SpringBoot.entities.Dashboard;
import com.example.SpringBoot.repositories.MesureTemporelleRepo;
import com.example.SpringBoot.repositories.DashboardRepo;
import com.example.SpringBoot.services.MesureTemporelleInterface;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Date;
import java.util.List;

@Service
public class MesureTemporelleImplement implements MesureTemporelleInterface {

    @Autowired
    private MesureTemporelleRepo mesureTemporelleRepo;

    @Autowired
    private DashboardRepo dashboardRepo;

    @Override
    public MesureTemporelle addMesure(MesureTemporelle mesure) {
        if (mesure.getDashboard() != null && mesure.getDashboard().getIdDashboard() != null) {
            Dashboard dashboard = dashboardRepo.findById(mesure.getDashboard().getIdDashboard())
                    .orElseThrow(() -> new RuntimeException("Dashboard not found with id: " + mesure.getDashboard().getIdDashboard()));
            mesure.setDashboard(dashboard);
        }

        if (mesure.getDateMesure() == null) {
            mesure.setDateMesure(new Date());
        }

        return mesureTemporelleRepo.save(mesure);
    }

    @Override
    public MesureTemporelle updateMesure(String id, MesureTemporelle mesure) {
        MesureTemporelle m = mesureTemporelleRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Mesure not found with id: " + id));

        if (mesure.getDateMesure() != null) m.setDateMesure(mesure.getDateMesure());
        if (mesure.getTypeMesure() != null) m.setTypeMesure(mesure.getTypeMesure());
        if (mesure.getPoids() != null) m.setPoids(mesure.getPoids());
        if (mesure.getTaille() != null) m.setTaille(mesure.getTaille());
        if (mesure.getImc() != null) m.setImc(mesure.getImc());
        if (mesure.getPourcentageMG() != null) m.setPourcentageMG(mesure.getPourcentageMG());
        if (mesure.getDonneesSpecifiques() != null) m.setDonneesSpecifiques(mesure.getDonneesSpecifiques());
        if (mesure.getRemarque() != null) m.setRemarque(mesure.getRemarque());

        if (mesure.getDashboard() != null && mesure.getDashboard().getIdDashboard() != null) {
            Dashboard dashboard = dashboardRepo.findById(mesure.getDashboard().getIdDashboard())
                    .orElseThrow(() -> new RuntimeException("Dashboard not found"));
            m.setDashboard(dashboard);
        }

        return mesureTemporelleRepo.save(m);
    }

    @Override
    public void deleteMesure(String id) {
        mesureTemporelleRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Mesure not found with id: " + id));
        mesureTemporelleRepo.deleteById(id);
    }

    @Override
    public MesureTemporelle getMesureById(String id) {
        return mesureTemporelleRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Mesure not found with id: " + id));
    }

    @Override
    public List<MesureTemporelle> getAllMesures() {
        return mesureTemporelleRepo.findAll();
    }

    @Override
    public List<MesureTemporelle> getMesuresByDashboardId(String dashboardId) {
        dashboardRepo.findById(dashboardId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found with id: " + dashboardId));
        return mesureTemporelleRepo.findByDashboard_IdDashboard(dashboardId);
    }

    @Override
    public List<MesureTemporelle> getMesuresByType(String typeMesure) {
        return mesureTemporelleRepo.findByTypeMesure(typeMesure);
    }

    @Override
    public List<MesureTemporelle> getMesuresByDateRange(Date startDate, Date endDate) {
        return mesureTemporelleRepo.findByDateMesureBetween(startDate, endDate);
    }

    @Override
    public List<MesureTemporelle> getMesuresByDashboardAndType(String dashboardId, String typeMesure) {
        dashboardRepo.findById(dashboardId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found with id: " + dashboardId));
        return mesureTemporelleRepo.findByDashboard_IdDashboardAndTypeMesure(dashboardId, typeMesure);
    }

    @Override
    public List<MesureTemporelle> getMesuresWithPoidsGreaterThan(Double poids) {
        return mesureTemporelleRepo.findByPoidsGreaterThan(poids);
    }

    @Override
    public List<MesureTemporelle> getMesuresWithIMCGreaterThan(Double imc) {
        return mesureTemporelleRepo.findByImcGreaterThan(imc);
    }

    @Override
    public List<MesureTemporelle> getMesuresWithPourcentageMGGreaterThan(Double pourcentageMG) {
        return mesureTemporelleRepo.findByPourcentageMGGreaterThan(pourcentageMG);
    }

    @Override
    public List<MesureTemporelle> getMesuresByDonneeSpecifique(String cle, Object valeur) {
        return mesureTemporelleRepo.findByDonneeSpecifique(cle, valeur);
    }

    @Override
    public MesureTemporelle getDerniereMesureByDashboardId(String dashboardId) {
        dashboardRepo.findById(dashboardId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found with id: " + dashboardId));
        return mesureTemporelleRepo.findFirstByDashboard_IdDashboardOrderByDateMesureDesc(dashboardId)
                .orElseThrow(() -> new RuntimeException("No mesures found for dashboard id: " + dashboardId));
    }

    @Override
    public MesureTemporelle getDerniereMesureByDashboardAndType(String dashboardId, String typeMesure) {
        dashboardRepo.findById(dashboardId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found with id: " + dashboardId));
        return mesureTemporelleRepo.findFirstByDashboard_IdDashboardAndTypeMesureOrderByDateMesureDesc(dashboardId, typeMesure)
                .orElseThrow(() -> new RuntimeException("No mesures of type " + typeMesure + " found for dashboard id: " + dashboardId));
    }

    @Override
    public Long countMesuresByDashboardId(String dashboardId) {
        return mesureTemporelleRepo.countByDashboard_IdDashboard(dashboardId);
    }

    @Override
    public void deleteAllMesuresByDashboardId(String dashboardId) {
        mesureTemporelleRepo.deleteByDashboard_IdDashboard(dashboardId);
    }

    @Override
    public List<MesureTemporelle> getMesuresRecentesByDashboardId(String dashboardId, int limit) {
        List<MesureTemporelle> toutesMesures = mesureTemporelleRepo.findByDashboard_IdDashboard(dashboardId);
        return toutesMesures.stream()
                .sorted((m1, m2) -> m2.getDateMesure().compareTo(m1.getDateMesure()))
                .limit(limit)
                .toList();
    }
}
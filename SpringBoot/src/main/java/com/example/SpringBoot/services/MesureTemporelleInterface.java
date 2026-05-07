package com.example.SpringBoot.services;

import com.example.SpringBoot.entities.MesureTemporelle;
import java.util.Date;
import java.util.List;

public interface MesureTemporelleInterface {
    MesureTemporelle addMesure(MesureTemporelle mesure);
    MesureTemporelle updateMesure(String id, MesureTemporelle mesure);
    void deleteMesure(String id);
    MesureTemporelle getMesureById(String id);
    List<MesureTemporelle> getAllMesures();
    List<MesureTemporelle> getMesuresByDashboardId(String dashboardId);
    List<MesureTemporelle> getMesuresByType(String typeMesure);
    List<MesureTemporelle> getMesuresByDateRange(Date startDate, Date endDate);
    List<MesureTemporelle> getMesuresByDashboardAndType(String dashboardId, String typeMesure);
    List<MesureTemporelle> getMesuresWithPoidsGreaterThan(Double poids);
    List<MesureTemporelle> getMesuresWithIMCGreaterThan(Double imc);
    List<MesureTemporelle> getMesuresWithPourcentageMGGreaterThan(Double pourcentageMG);
    List<MesureTemporelle> getMesuresByDonneeSpecifique(String cle, Object valeur);
    MesureTemporelle getDerniereMesureByDashboardId(String dashboardId);
    MesureTemporelle getDerniereMesureByDashboardAndType(String dashboardId, String typeMesure);
    List<MesureTemporelle> getMesuresRecentesByDashboardId(String dashboardId, int limit);
    Long countMesuresByDashboardId(String dashboardId);
    void deleteAllMesuresByDashboardId(String dashboardId);
}
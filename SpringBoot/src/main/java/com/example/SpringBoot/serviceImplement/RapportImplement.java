package com.example.SpringBoot.serviceImplement;

import com.example.SpringBoot.entities.*;
import com.example.SpringBoot.repositories.*;
import com.example.SpringBoot.services.RapportInterface;
import com.itextpdf.text.*;
import com.itextpdf.text.Document;
import com.itextpdf.text.pdf.*;
import org.apache.poi.xwpf.usermodel.*;
import org.apache.poi.util.Units;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.bson.types.Binary;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.List;
import java.util.stream.Collectors;
import java.awt.Color;
import java.awt.BasicStroke;
import java.io.IOException;

import org.jfree.chart.ChartFactory;
import org.jfree.chart.ChartUtils;
import org.jfree.chart.JFreeChart;
import org.jfree.chart.plot.PlotOrientation;
import org.jfree.chart.plot.CategoryPlot;
import org.jfree.chart.renderer.category.LineAndShapeRenderer;
import org.jfree.data.category.DefaultCategoryDataset;
import org.jfree.data.general.DefaultPieDataset;
import org.jfree.chart.axis.NumberAxis;
import org.jfree.chart.axis.CategoryAxis;
import org.jfree.chart.axis.CategoryLabelPositions;
import org.jfree.chart.labels.StandardCategoryItemLabelGenerator;

@Service
public class RapportImplement implements RapportInterface {

    @Autowired
    private AthleteRepo athleteRepo;

    @Autowired
    private DashboardRepo dashboardRepo;

    @Autowired
    private MesureTemporelleRepo mesureRepo;

    @Autowired
    private PerformanceRepo performanceRepo;

    @Autowired
    private ConseilRepo conseilRepo;

    @Autowired
    private RapportRepo rapportRepo;

    @Autowired
    private UserRepo userRepo;

    private final SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy HH:mm");
    private final SimpleDateFormat dateOnlyFormat = new SimpleDateFormat("dd/MM/yyyy");
    private final SimpleDateFormat chartDateFormat = new SimpleDateFormat("dd MMM");

    @Override
    public Rapport genererRapport(String athleteId, String typeRapport, Date dateDebut, Date dateFin) {
        Athlete athlete = athleteRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("Athlete not found"));

        UserEntity user = userRepo.findById(athleteId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        Dashboard dashboard = dashboardRepo.findByAthlete_Id(athleteId)
                .orElseThrow(() -> new RuntimeException("Dashboard not found"));

        if (dashboard.getNomAthlete() == null || dashboard.getNomAthlete().isEmpty()) {
            dashboard.setNomAthlete(user.getNomComplet());
            dashboardRepo.save(dashboard);
        }

        List<MesureTemporelle> mesures = mesureRepo.findByDashboard_IdDashboard(dashboard.getIdDashboard())
                .stream()
                .filter(m -> m.getDateMesure().after(dateDebut) && m.getDateMesure().before(dateFin))
                .sorted((m1, m2) -> m2.getDateMesure().compareTo(m1.getDateMesure()))
                .collect(Collectors.toList());

        List<Performance> performances = performanceRepo.findByDashboard_IdDashboard(dashboard.getIdDashboard())
                .stream()
                .filter(p -> p.getDate().after(dateDebut) && p.getDate().before(dateFin))
                .sorted((p1, p2) -> p2.getDate().compareTo(p1.getDate()))
                .collect(Collectors.toList());

        List<Conseil> conseils = conseilRepo.findByAthlete_Id(athleteId);

        Rapport rapport = new Rapport();
        rapport.setAthlete(athlete);
        rapport.setDashboard(dashboard);
        rapport.setDateGeneration(new Date());
        rapport.setTypeRapport(typeRapport);
        rapport.setTitre("Rapport Athlete - " + user.getNomComplet() + " - " + dateOnlyFormat.format(new Date()));
        rapport.setDateDebut(dateDebut);
        rapport.setDateFin(dateFin);
        rapport.setSaison(dashboard.getSaison());

        Map<String, Object> resume = new HashMap<>();
        resume.put("nom", user.getNomComplet());
        resume.put("licence", dashboard.getLicence());
        resume.put("age", dashboard.getAge());
        resume.put("poste", dashboard.getPoste());
        resume.put("categorie", dashboard.getCatégorie());
        resume.put("saison", dashboard.getSaison());
        resume.put("email", user.getEmail());
        resume.put("specialite", athlete.getSpecialiteAthlete());
        rapport.setResumeAthlete(resume);

        List<Map<String, Object>> dernieresMesures = new ArrayList<>();
        for (MesureTemporelle m : mesures.stream().limit(5).collect(Collectors.toList())) {
            Map<String, Object> map = new HashMap<>();
            map.put("date", dateFormat.format(m.getDateMesure()));
            map.put("type", m.getTypeMesure());
            map.put("poids", m.getPoids());
            map.put("taille", m.getTaille());
            map.put("imc", m.getImc());
            map.put("pourcentageMG", m.getPourcentageMG());
            map.put("donneesSpecifiques", m.getDonneesSpecifiques());
            dernieresMesures.add(map);
        }
        rapport.setDernieresMesures(dernieresMesures);

        List<Map<String, Object>> dernieresPerformances = new ArrayList<>();
        for (Performance p : performances.stream().limit(5).collect(Collectors.toList())) {
            Map<String, Object> map = new HashMap<>();
            map.put("date", dateFormat.format(p.getDate()));
            map.put("vitesse", p.getVitesse());
            map.put("endurance", p.getEndurance());
            map.put("force", p.getForce());
            map.put("indicateursSpecifiques", p.getIndicateursSpecifiques());
            dernieresPerformances.add(map);
        }
        rapport.setDernieresPerformances(dernieresPerformances);

        List<Map<String, Object>> conseilsActifs = new ArrayList<>();
        for (Conseil c : conseils) {
            Map<String, Object> map = new HashMap<>();
            map.put("categorie", c.getList().get(0));
            map.put("conseil", c.getList().get(1));
            map.put("priorite", c.getList().get(2));
            conseilsActifs.add(map);
        }
        rapport.setConseilsActifs(conseilsActifs);

        Map<String, Object> stats = new HashMap<>();
        Double poidsMoyen = mesures.stream()
                .map(MesureTemporelle::getPoids)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0);

        Double imcMoyen = mesures.stream()
                .map(MesureTemporelle::getImc)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0);

        Double mgMoyen = mesures.stream()
                .map(MesureTemporelle::getPourcentageMG)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0);

        Double vmaMoyenne = performances.stream()
                .map(p -> p.getIndicateursSpecifiques() != null ? p.getIndicateursSpecifiques().get("vma") : null)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0);

        Double vo2maxMoyen = performances.stream()
                .map(p -> p.getIndicateursSpecifiques() != null ? p.getIndicateursSpecifiques().get("vo2max") : null)
                .filter(Objects::nonNull)
                .mapToDouble(Double::doubleValue)
                .average().orElse(0);

        Double valeurAthleteMoyen = mesures.stream()
                .map(m -> m.getDonneesSpecifiques() != null ? m.getDonneesSpecifiques().get("valeur_athlete") : null)
                .filter(Objects::nonNull)
                .mapToDouble(v -> ((Number) v).doubleValue())
                .average().orElse(0);

        Double blessureMoyen = mesures.stream()
                .map(m -> m.getDonneesSpecifiques() != null ? m.getDonneesSpecifiques().get("pourcentage_blessure") : null)
                .filter(Objects::nonNull)
                .mapToDouble(v -> ((Number) v).doubleValue())
                .average().orElse(0);

        stats.put("nombreMesures", mesures.size());
        stats.put("nombrePerformances", performances.size());
        stats.put("nombreConseils", conseils.size());
        stats.put("poidsMoyen", Math.round(poidsMoyen * 100) / 100.0);
        stats.put("imcMoyen", Math.round(imcMoyen * 100) / 100.0);
        stats.put("mgMoyen", Math.round(mgMoyen * 100) / 100.0);
        stats.put("vmaMoyenne", Math.round(vmaMoyenne * 100) / 100.0);
        stats.put("vo2maxMoyen", Math.round(vo2maxMoyen * 100) / 100.0);
        stats.put("valeurAthleteMoyen", Math.round(valeurAthleteMoyen * 100) / 100.0);
        stats.put("blessureMoyen", Math.round(blessureMoyen * 100) / 100.0);

        if (mesures.size() >= 2) {
            MesureTemporelle premiere = mesures.get(mesures.size() - 1);
            MesureTemporelle derniere = mesures.get(0);

            if (premiere.getPoids() != null && derniere.getPoids() != null) {
                double progressionPoids = ((derniere.getPoids() - premiere.getPoids()) / premiere.getPoids()) * 100;
                stats.put("progressionPoids", Math.round(progressionPoids * 10) / 10.0);
            }

            if (premiere.getImc() != null && derniere.getImc() != null) {
                double progressionIMC = ((derniere.getImc() - premiere.getImc()) / premiere.getImc()) * 100;
                stats.put("progressionIMC", Math.round(progressionIMC * 10) / 10.0);
            }

            if (premiere.getPourcentageMG() != null && derniere.getPourcentageMG() != null) {
                double progressionMG = ((derniere.getPourcentageMG() - premiere.getPourcentageMG()) / premiere.getPourcentageMG()) * 100;
                stats.put("progressionMG", Math.round(progressionMG * 10) / 10.0);
            }
        }

        if (performances.size() >= 2) {
            Performance premiere = performances.get(performances.size() - 1);
            Performance derniere = performances.get(0);

            if (premiere.getIndicateursSpecifiques() != null && derniere.getIndicateursSpecifiques() != null) {
                Double vmaPremiere = premiere.getIndicateursSpecifiques().get("vma");
                Double vmaDerniere = derniere.getIndicateursSpecifiques().get("vma");
                if (vmaPremiere != null && vmaDerniere != null && vmaPremiere > 0) {
                    double progressionVMA = ((vmaDerniere - vmaPremiere) / vmaPremiere) * 100;
                    stats.put("progressionVMA", Math.round(progressionVMA * 10) / 10.0);
                }
            }
        }

        rapport.setStatistiquesGlobales(stats);

        // Trier par date croissante pour les graphiques
        List<MesureTemporelle> mesuresChrono = mesures.stream()
                .sorted((m1, m2) -> m1.getDateMesure().compareTo(m2.getDateMesure()))
                .collect(Collectors.toList());

        List<Performance> performancesChrono = performances.stream()
                .sorted((p1, p2) -> p1.getDate().compareTo(p2.getDate()))
                .collect(Collectors.toList());

        Map<String, Object> graphiques = new HashMap<>();

        if (mesuresChrono.size() > 0) {
            graphiques.put("evolutionIMC", genererGraphiqueIMCCommeChartJS(mesuresChrono));
            graphiques.put("evolutionMG", genererGraphiqueMGCommeChartJS(mesuresChrono));
            graphiques.put("evolutionBlessure", genererGraphiqueBlessureCommeChartJS(mesuresChrono));
            graphiques.put("evolutionValeurAthlete", genererGraphiqueValeurAthleteCommeChartJS(mesuresChrono));
        }

        if (performancesChrono.size() > 0) {
            graphiques.put("evolutionVMA", genererGraphiqueVMACommeChartJS(performancesChrono));
            graphiques.put("evolutionVO2max", genererGraphiqueVO2maxCommeChartJS(performancesChrono));
        }

        graphiques.put("distributionMesures", genererGraphiqueDistributionCommeChartJS(mesuresChrono));

        // ===================== SWIMMING CHARTS (PLIS & MENSURATIONS) =====================
        if (mesuresChrono != null && !mesuresChrono.isEmpty()) {
            byte[] plisChart = genererGraphiquePlisEvolution(mesuresChrono);
            if (plisChart != null) {
                graphiques.put("evolutionPlis", plisChart);
            }

            byte[] mensurationsChart = genererGraphiqueMensurationsEvolution(mesuresChrono);
            if (mensurationsChart != null) {
                graphiques.put("evolutionMensurations", mensurationsChart);
            }
        }

        // ===================== BASKETBALL CHARTS (SHOOTING, ADVANCED METRICS, PER-GAME STATS) =====================
        if (mesuresChrono != null && !mesuresChrono.isEmpty()) {
            // Find the latest measure that has basketball data
            MesureTemporelle latestBasketball = null;
            for (int i = mesuresChrono.size() - 1; i >= 0; i--) {
                Map<String, Object> spec = mesuresChrono.get(i).getDonneesSpecifiques();
                if (spec != null && (spec.containsKey("field_goals_percentage") || spec.containsKey("per")
                        || spec.containsKey("game_score") || spec.containsKey("steals_per_game"))) {
                    latestBasketball = mesuresChrono.get(i);
                    break;
                }
            }

            if (latestBasketball != null) {
                byte[] shootingChart = genererGraphiqueBasketballShooting(latestBasketball);
                if (shootingChart != null) {
                    graphiques.put("basketballShooting", shootingChart);
                }

                byte[] advancedChart = genererGraphiqueBasketballAdvancedMetrics(latestBasketball);
                if (advancedChart != null) {
                    graphiques.put("basketballAdvancedMetrics", advancedChart);
                }

                byte[] perGameChart = genererGraphiqueBasketballPerGameStats(latestBasketball);
                if (perGameChart != null) {
                    graphiques.put("basketballPerGameStats", perGameChart);
                }
            }
        }

        rapport.setGraphiques(graphiques);

        return rapportRepo.save(rapport);
    }

    /**
     * Génère les labels pour les dates - gère les dates identiques
     */
    private String generateUniqueDateLabel(Date date, int index, int totalForDate) {
        String baseLabel = chartDateFormat.format(date);
        if (totalForDate > 1) {
            char suffix = (char) ('a' + index);
            return baseLabel + " (" + suffix + ")";
        }
        return baseLabel;
    }

    /**
     * Génère un graphique d'évolution de l'IMC style Chart.js
     */
    private byte[] genererGraphiqueIMCCommeChartJS(List<MesureTemporelle> mesures) {
        List<MesureTemporelle> mesuresAvecIMC = mesures.stream()
                .filter(m -> m.getImc() != null && m.getImc() > 0)
                .collect(Collectors.toList());

        if (mesuresAvecIMC.isEmpty()) return null;

        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresAvecIMC) {
            String dateKey = chartDateFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> mesuresSameDay = entry.getValue();
            for (int i = 0; i < mesuresSameDay.size(); i++) {
                MesureTemporelle m = mesuresSameDay.get(i);
                String label = generateUniqueDateLabel(m.getDateMesure(), i, mesuresSameDay.size());
                dataset.addValue(m.getImc(), "IMC", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(59, 130, 246));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(59, 130, 246, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(59, 130, 246));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique d'évolution de la Masse Grasse style Chart.js
     */
    private byte[] genererGraphiqueMGCommeChartJS(List<MesureTemporelle> mesures) {
        List<MesureTemporelle> mesuresAvecMG = mesures.stream()
                .filter(m -> m.getPourcentageMG() != null && m.getPourcentageMG() > 0)
                .collect(Collectors.toList());

        if (mesuresAvecMG.isEmpty()) return null;

        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresAvecMG) {
            String dateKey = chartDateFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> mesuresSameDay = entry.getValue();
            for (int i = 0; i < mesuresSameDay.size(); i++) {
                MesureTemporelle m = mesuresSameDay.get(i);
                String label = generateUniqueDateLabel(m.getDateMesure(), i, mesuresSameDay.size());
                dataset.addValue(m.getPourcentageMG(), "Masse Grasse (%)", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(239, 68, 68));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(239, 68, 68, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(239, 68, 68));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique d'évolution du Risque Blessure style Chart.js
     */
    private byte[] genererGraphiqueBlessureCommeChartJS(List<MesureTemporelle> mesures) {
        List<MesureTemporelle> mesuresAvecBlessure = mesures.stream()
                .filter(m -> m.getDonneesSpecifiques() != null &&
                        m.getDonneesSpecifiques().containsKey("pourcentage_blessure") &&
                        ((Number) m.getDonneesSpecifiques().get("pourcentage_blessure")).doubleValue() > 0)
                .collect(Collectors.toList());

        if (mesuresAvecBlessure.isEmpty()) return null;

        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresAvecBlessure) {
            String dateKey = chartDateFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> mesuresSameDay = entry.getValue();
            for (int i = 0; i < mesuresSameDay.size(); i++) {
                MesureTemporelle m = mesuresSameDay.get(i);
                String label = generateUniqueDateLabel(m.getDateMesure(), i, mesuresSameDay.size());
                Number value = (Number) m.getDonneesSpecifiques().get("pourcentage_blessure");
                dataset.addValue(value.doubleValue(), "Risque Blessure (%)", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(220, 38, 38));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(220, 38, 38, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(220, 38, 38));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique d'évolution de la VMA style Chart.js
     */
    private byte[] genererGraphiqueVMACommeChartJS(List<Performance> performances) {
        List<Performance> perfsAvecVMA = performances.stream()
                .filter(p -> p.getIndicateursSpecifiques() != null &&
                        p.getIndicateursSpecifiques().containsKey("vma") &&
                        p.getIndicateursSpecifiques().get("vma") > 0)
                .collect(Collectors.toList());

        if (perfsAvecVMA.isEmpty()) return null;

        Map<String, List<Performance>> groupedByDate = new LinkedHashMap<>();
        for (Performance p : perfsAvecVMA) {
            String dateKey = chartDateFormat.format(p.getDate());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(p);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<Performance>> entry : groupedByDate.entrySet()) {
            List<Performance> perfsSameDay = entry.getValue();
            for (int i = 0; i < perfsSameDay.size(); i++) {
                Performance p = perfsSameDay.get(i);
                String label = generateUniqueDateLabel(p.getDate(), i, perfsSameDay.size());
                dataset.addValue(p.getIndicateursSpecifiques().get("vma"), "VMA (km/h)", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(16, 185, 129));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(16, 185, 129, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(16, 185, 129));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique d'évolution du VO2max style Chart.js
     */
    private byte[] genererGraphiqueVO2maxCommeChartJS(List<Performance> performances) {
        List<Performance> perfsAvecVO2 = performances.stream()
                .filter(p -> p.getIndicateursSpecifiques() != null &&
                        p.getIndicateursSpecifiques().containsKey("vo2max") &&
                        p.getIndicateursSpecifiques().get("vo2max") > 0)
                .collect(Collectors.toList());

        if (perfsAvecVO2.isEmpty()) return null;

        Map<String, List<Performance>> groupedByDate = new LinkedHashMap<>();
        for (Performance p : perfsAvecVO2) {
            String dateKey = chartDateFormat.format(p.getDate());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(p);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<Performance>> entry : groupedByDate.entrySet()) {
            List<Performance> perfsSameDay = entry.getValue();
            for (int i = 0; i < perfsSameDay.size(); i++) {
                Performance p = perfsSameDay.get(i);
                String label = generateUniqueDateLabel(p.getDate(), i, perfsSameDay.size());
                dataset.addValue(p.getIndicateursSpecifiques().get("vo2max"), "VO2max (ml/kg/min)", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(139, 92, 246));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(139, 92, 246, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(139, 92, 246));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique d'évolution de la Valeur Athlète style Chart.js
     */
    private byte[] genererGraphiqueValeurAthleteCommeChartJS(List<MesureTemporelle> mesures) {
        List<MesureTemporelle> mesuresAvecValeur = mesures.stream()
                .filter(m -> m.getDonneesSpecifiques() != null &&
                        m.getDonneesSpecifiques().containsKey("valeur_athlete") &&
                        ((Number) m.getDonneesSpecifiques().get("valeur_athlete")).doubleValue() > 0)
                .collect(Collectors.toList());

        if (mesuresAvecValeur.isEmpty()) return null;

        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresAvecValeur) {
            String dateKey = chartDateFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> mesuresSameDay = entry.getValue();
            for (int i = 0; i < mesuresSameDay.size(); i++) {
                MesureTemporelle m = mesuresSameDay.get(i);
                String label = generateUniqueDateLabel(m.getDateMesure(), i, mesuresSameDay.size());
                Number value = (Number) m.getDonneesSpecifiques().get("valeur_athlete");
                dataset.addValue(value.doubleValue(), "Valeur Athlète (0-100)", label);
            }
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        renderer.setSeriesShapesVisible(0, true);
        renderer.setSeriesLinesVisible(0, true);
        renderer.setSeriesShape(0, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
        renderer.setSeriesPaint(0, new Color(245, 158, 11));
        renderer.setSeriesStroke(0, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        renderer.setSeriesFillPaint(0, new Color(245, 158, 11, 30));
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 9));
        renderer.setDefaultItemLabelPaint(new Color(245, 158, 11));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Génère un graphique de distribution style Chart.js
     */
    private byte[] genererGraphiqueDistributionCommeChartJS(List<MesureTemporelle> mesures) {
        if (mesures.isEmpty()) return null;

        DefaultPieDataset dataset = new DefaultPieDataset();

        Map<String, Long> distribution = mesures.stream()
                .map(MesureTemporelle::getTypeMesure)
                .filter(Objects::nonNull)
                .collect(Collectors.groupingBy(type -> type, Collectors.counting()));

        distribution.forEach(dataset::setValue);

        JFreeChart chart = ChartFactory.createPieChart(
                null, dataset, true, true, false
        );

        chart.setBackgroundPaint(Color.WHITE);
        chart.getLegend().setItemFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        chart.getPlot().setBackgroundPaint(new Color(248, 250, 252));

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 700, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Generates Plis evolution chart (Swimming) - Handles multiple measures on same date
     * Only creates chart if at least one value > 0
     */
    private byte[] genererGraphiquePlisEvolution(List<MesureTemporelle> mesures) {
        if (mesures == null || mesures.isEmpty()) return null;

        // Filter mesures that have plis data with at least one non-zero value
        List<MesureTemporelle> mesuresWithPlis = new ArrayList<>();
        for (MesureTemporelle m : mesures) {
            Map<String, Object> spec = m.getDonneesSpecifiques();
            if (spec != null && spec.containsKey("plis")) {
                Object plisObj = spec.get("plis");
                if (plisObj != null) {
                    List<Number> values = parsePlisData(plisObj);
                    // Only include if at least one value > 0
                    boolean hasNonZero = false;
                    for (Number val : values) {
                        if (val != null && val.doubleValue() > 0) {
                            hasNonZero = true;
                            break;
                        }
                    }
                    if (hasNonZero) {
                        mesuresWithPlis.add(m);
                    }
                }
            }
        }

        if (mesuresWithPlis.size() < 2) return null;

        // Sort by date
        mesuresWithPlis.sort((a, b) -> a.getDateMesure().compareTo(b.getDateMesure()));

        // Group by date to handle multiple measures on same day
        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresWithPlis) {
            String dateKey = dateOnlyFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        // Plis names
        String[] plisNames = {"Sous-scapulaire", "Abdominal", "Cuisse", "Supra-iliaque"};

        // Create dataset
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Generate labels with suffixes for multiple measures on same day
        List<String> allLabels = new ArrayList<>();
        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> sameDayMeasures = entry.getValue();
            // Sort same day measures by time if available, otherwise by original order
            sameDayMeasures.sort((a, b) -> a.getDateMesure().compareTo(b.getDateMesure()));

            for (int idx = 0; idx < sameDayMeasures.size(); idx++) {
                MesureTemporelle m = sameDayMeasures.get(idx);
                String label;
                if (sameDayMeasures.size() > 1) {
                    // Use letter suffix for multiple measures on same day
                    char suffix = (char) ('a' + idx);
                    label = entry.getKey() + " (" + suffix + ")";
                } else {
                    label = entry.getKey();
                }
                allLabels.add(label);

                Map<String, Object> spec = m.getDonneesSpecifiques();
                Object plisObj = spec.get("plis");
                List<Number> plisValues = parsePlisData(plisObj);

                // SAFE: use Math.min to avoid index out of bounds
                int maxValues = Math.min(plisValues.size(), plisNames.length);
                for (int i = 0; i < maxValues; i++) {
                    dataset.addValue(plisValues.get(i).doubleValue(), plisNames[i], label);
                }
            }
        }

        // If no data was added to dataset, return null
        if (dataset.getRowCount() == 0) {
            return null;
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, true, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        // Rotate labels if needed
        if (allLabels.size() > 5) {
            domainAxis.setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        }

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);
        rangeAxis.setLabel("Épaisseur (mm)");

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        Color[] colors = {new Color(59, 130, 246), new Color(239, 68, 68),
                new Color(16, 185, 129), new Color(245, 158, 11)};

        // SAFE: Only iterate up to the number of rows in the dataset
        int seriesCount = Math.min(dataset.getRowCount(), plisNames.length);
        for (int i = 0; i < seriesCount; i++) {
            // Check if this series has any data
            boolean hasData = false;
            for (int col = 0; col < dataset.getColumnCount(); col++) {
                Number value = dataset.getValue(i, col);
                if (value != null && value.doubleValue() > 0) {
                    hasData = true;
                    break;
                }
            }
            if (!hasData) continue;

            renderer.setSeriesShapesVisible(i, true);
            renderer.setSeriesLinesVisible(i, true);
            renderer.setSeriesShape(i, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
            renderer.setSeriesPaint(i, colors[i % colors.length]);
            renderer.setSeriesStroke(i, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            renderer.setSeriesFillPaint(i, new Color(colors[i % colors.length].getRed(),
                    colors[i % colors.length].getGreen(),
                    colors[i % colors.length].getBlue(), 30));
        }

        plot.setRenderer(renderer);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Generates Mensurations evolution chart (Swimming) - Handles multiple measures on same date
     * Only creates chart if at least one value > 0
     */
    private byte[] genererGraphiqueMensurationsEvolution(List<MesureTemporelle> mesures) {
        if (mesures == null || mesures.isEmpty()) return null;

        // Filter mesures that have mensurations data with at least one non-zero value
        List<MesureTemporelle> mesuresWithMensurations = new ArrayList<>();
        for (MesureTemporelle m : mesures) {
            Map<String, Object> spec = m.getDonneesSpecifiques();
            if (spec != null && spec.containsKey("mensurations")) {
                Object mensObj = spec.get("mensurations");
                if (mensObj != null) {
                    List<Number> values = parseMensurationsData(mensObj);
                    // Only include if at least one value > 0
                    boolean hasNonZero = false;
                    for (Number val : values) {
                        if (val != null && val.doubleValue() > 0) {
                            hasNonZero = true;
                            break;
                        }
                    }
                    if (hasNonZero) {
                        mesuresWithMensurations.add(m);
                    }
                }
            }
        }

        if (mesuresWithMensurations.size() < 2) return null;

        // Sort by date
        mesuresWithMensurations.sort((a, b) -> a.getDateMesure().compareTo(b.getDateMesure()));

        // Group by date to handle multiple measures on same day
        Map<String, List<MesureTemporelle>> groupedByDate = new LinkedHashMap<>();
        for (MesureTemporelle m : mesuresWithMensurations) {
            String dateKey = dateOnlyFormat.format(m.getDateMesure());
            groupedByDate.computeIfAbsent(dateKey, k -> new ArrayList<>()).add(m);
        }

        // Mensurations names
        String[] mensNames = {"Bras", "Avant-bras", "Poitrine", "Taille", "Hanche", "Cuisse"};

        // Create dataset
        DefaultCategoryDataset dataset = new DefaultCategoryDataset();

        // Generate labels with suffixes for multiple measures on same day
        List<String> allLabels = new ArrayList<>();
        for (Map.Entry<String, List<MesureTemporelle>> entry : groupedByDate.entrySet()) {
            List<MesureTemporelle> sameDayMeasures = entry.getValue();
            // Sort same day measures by time if available, otherwise by original order
            sameDayMeasures.sort((a, b) -> a.getDateMesure().compareTo(b.getDateMesure()));

            for (int idx = 0; idx < sameDayMeasures.size(); idx++) {
                MesureTemporelle m = sameDayMeasures.get(idx);
                String label;
                if (sameDayMeasures.size() > 1) {
                    // Use letter suffix for multiple measures on same day
                    char suffix = (char) ('a' + idx);
                    label = entry.getKey() + " (" + suffix + ")";
                } else {
                    label = entry.getKey();
                }
                allLabels.add(label);

                Map<String, Object> spec = m.getDonneesSpecifiques();
                Object mensObj = spec.get("mensurations");
                List<Number> mensValues = parseMensurationsData(mensObj);

                // Add values to dataset - SAFE: use Math.min to avoid index out of bounds
                int maxValues = Math.min(mensValues.size(), mensNames.length);
                for (int i = 0; i < maxValues; i++) {
                    dataset.addValue(mensValues.get(i).doubleValue(), mensNames[i], label);
                }
            }
        }

        // If no data was added to dataset, return null
        if (dataset.getRowCount() == 0) {
            return null;
        }

        JFreeChart chart = ChartFactory.createLineChart(
                null, null, null, dataset,
                PlotOrientation.VERTICAL, true, false, false
        );

        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        // Rotate labels if needed
        if (allLabels.size() > 5) {
            domainAxis.setCategoryLabelPositions(CategoryLabelPositions.UP_45);
        }

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);
        rangeAxis.setLabel("Tour (cm)");

        LineAndShapeRenderer renderer = (LineAndShapeRenderer) plot.getRenderer();
        Color[] colors = {new Color(59, 130, 246), new Color(239, 68, 68),
                new Color(16, 185, 129), new Color(245, 158, 11),
                new Color(139, 92, 246), new Color(236, 72, 153)};

        // SAFE: Only iterate up to the number of rows in the dataset
        int seriesCount = Math.min(dataset.getRowCount(), mensNames.length);
        for (int i = 0; i < seriesCount; i++) {
            // Check if this series has any data
            boolean hasData = false;
            for (int col = 0; col < dataset.getColumnCount(); col++) {
                Number value = dataset.getValue(i, col);
                if (value != null && value.doubleValue() > 0) {
                    hasData = true;
                    break;
                }
            }
            if (!hasData) continue;

            renderer.setSeriesShapesVisible(i, true);
            renderer.setSeriesLinesVisible(i, true);
            renderer.setSeriesShape(i, new java.awt.geom.Ellipse2D.Double(-4, -4, 8, 8));
            renderer.setSeriesPaint(i, colors[i % colors.length]);
            renderer.setSeriesStroke(i, new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            renderer.setSeriesFillPaint(i, new Color(colors[i % colors.length].getRed(),
                    colors[i % colors.length].getGreen(),
                    colors[i % colors.length].getBlue(), 30));
        }

        plot.setRenderer(renderer);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Parse plis data (can be array, JSON string, or comma-separated string)
     */
    private List<Number> parsePlisData(Object plisObj) {
        List<Number> values = new ArrayList<>();

        if (plisObj == null) return values;

        if (plisObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) plisObj;
            for (Object item : list) {
                if (item instanceof Number) {
                    values.add((Number) item);
                } else if (item instanceof String) {
                    try {
                        values.add(Double.parseDouble((String) item));
                    } catch (NumberFormatException e) {}
                }
            }
        } else if (plisObj instanceof String) {
            String str = (String) plisObj;
            try {
                // Try JSON array
                if (str.startsWith("[")) {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    List<Double> parsed = mapper.readValue(str,
                            new com.fasterxml.jackson.core.type.TypeReference<List<Double>>() {});
                    values.addAll(parsed);
                } else {
                    // Try comma-separated
                    String[] parts = str.split(",");
                    for (String part : parts) {
                        try {
                            values.add(Double.parseDouble(part.trim()));
                        } catch (NumberFormatException e) {}
                    }
                }
            } catch (Exception e) {
                // Fallback: try comma-separated
                String[] parts = str.split(",");
                for (String part : parts) {
                    try {
                        values.add(Double.parseDouble(part.trim()));
                    } catch (NumberFormatException ex) {}
                }
            }
        } else if (plisObj instanceof Number[]) {
            Number[] arr = (Number[]) plisObj;
            for (Number n : arr) {
                values.add(n);
            }
        }

        return values;
    }

    /**
     * Parse mensurations data (can be array, JSON string, or comma-separated string)
     */
    private List<Number> parseMensurationsData(Object mensObj) {
        List<Number> values = new ArrayList<>();

        if (mensObj == null) return values;

        if (mensObj instanceof List) {
            @SuppressWarnings("unchecked")
            List<Object> list = (List<Object>) mensObj;
            for (Object item : list) {
                if (item instanceof Number) {
                    values.add((Number) item);
                } else if (item instanceof String) {
                    try {
                        values.add(Double.parseDouble((String) item));
                    } catch (NumberFormatException e) {}
                }
            }
        } else if (mensObj instanceof String) {
            String str = (String) mensObj;
            try {
                // Try JSON array
                if (str.startsWith("[")) {
                    com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
                    List<Double> parsed = mapper.readValue(str,
                            new com.fasterxml.jackson.core.type.TypeReference<List<Double>>() {});
                    values.addAll(parsed);
                } else {
                    // Try comma-separated
                    String[] parts = str.split(",");
                    for (String part : parts) {
                        try {
                            values.add(Double.parseDouble(part.trim()));
                        } catch (NumberFormatException e) {}
                    }
                }
            } catch (Exception e) {
                // Fallback: try comma-separated
                String[] parts = str.split(",");
                for (String part : parts) {
                    try {
                        values.add(Double.parseDouble(part.trim()));
                    } catch (NumberFormatException ex) {}
                }
            }
        } else if (mensObj instanceof Number[]) {
            Number[] arr = (Number[]) mensObj;
            for (Number n : arr) {
                values.add(n);
            }
        }

        return values;
    }

    // ========== MÉTHODES BACKWARD COMPATIBILITY ==========

    private byte[] genererGraphiqueIMC(List<MesureTemporelle> mesures) {
        return genererGraphiqueIMCCommeChartJS(mesures);
    }

    private byte[] genererGraphiqueMG(List<MesureTemporelle> mesures) {
        return genererGraphiqueMGCommeChartJS(mesures);
    }

    private byte[] genererGraphiqueBlessure(List<MesureTemporelle> mesures) {
        return genererGraphiqueBlessureCommeChartJS(mesures);
    }

    private byte[] genererGraphiqueVMA(List<Performance> performances) {
        return genererGraphiqueVMACommeChartJS(performances);
    }

    private byte[] genererGraphiqueVO2max(List<Performance> performances) {
        return genererGraphiqueVO2maxCommeChartJS(performances);
    }

    private byte[] genererGraphiqueValeurAthlete(List<MesureTemporelle> mesures) {
        return genererGraphiqueValeurAthleteCommeChartJS(mesures);
    }

    private byte[] genererGraphiqueDistribution(List<MesureTemporelle> mesures) {
        return genererGraphiqueDistributionCommeChartJS(mesures);
    }

    // ===================== BASKETBALL CHART METHODS =====================

    /**
     * Generates a bar chart for basketball shooting percentages (FG%, 3P%, FT%, TS%)
     */
    private byte[] genererGraphiqueBasketballShooting(MesureTemporelle mesure) {
        if (mesure == null || mesure.getDonneesSpecifiques() == null) return null;

        Map<String, Object> ds = mesure.getDonneesSpecifiques();

        String[][] metrics = {
                {"field_goals_percentage", "Field Goals %"},
                {"three_point_percentage", "3 Points %"},
                {"free_throw_percentage", "Lancers Francs %"},
                {"true_shooting_pct", "True Shooting %"}
        };

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<String> validLabels = new ArrayList<>();

        for (String[] metric : metrics) {
            if (ds.containsKey(metric[0]) && ds.get(metric[0]) != null) {
                double value = ((Number) ds.get(metric[0])).doubleValue();
                dataset.addValue(value, "Shooting %", metric[1]);
                validLabels.add(metric[1]);
            }
        }

        if (validLabels.isEmpty()) return null;

        JFreeChart chart = ChartFactory.createBarChart(
                null, null, "Pourcentage (%)", dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        styleBarChart(chart, new Color[]{
                new Color(59, 130, 246), new Color(239, 68, 68),
                new Color(16, 185, 129), new Color(245, 158, 11)
        }, validLabels.size());

        // Set Y axis 0-100
        CategoryPlot plot = chart.getCategoryPlot();
        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setRange(0, 100);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Generates a bar chart for basketball advanced metrics (PER, Game Score, Efficiency, Usage Rate, Win Shares, BPM, VORP)
     */
    private byte[] genererGraphiqueBasketballAdvancedMetrics(MesureTemporelle mesure) {
        if (mesure == null || mesure.getDonneesSpecifiques() == null) return null;

        Map<String, Object> ds = mesure.getDonneesSpecifiques();

        String[][] metrics = {
                {"per", "PER"},
                {"game_score", "Game Score"},
                {"efficiency_rating", "Efficiency"},
                {"usage_rate", "Usage Rate %"},
                {"win_shares", "Win Shares"},
                {"box_plus_minus", "BPM"},
                {"value_over_replacement", "VORP"}
        };

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<String> validLabels = new ArrayList<>();

        for (String[] metric : metrics) {
            if (ds.containsKey(metric[0]) && ds.get(metric[0]) != null) {
                double value = ((Number) ds.get(metric[0])).doubleValue();
                dataset.addValue(value, "Métriques", metric[1]);
                validLabels.add(metric[1]);
            }
        }

        if (validLabels.isEmpty()) return null;

        JFreeChart chart = ChartFactory.createBarChart(
                null, null, "Valeur", dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        styleBarChart(chart, new Color[]{
                new Color(59, 130, 246), new Color(239, 68, 68),
                new Color(16, 185, 129), new Color(245, 158, 11),
                new Color(139, 92, 246), new Color(236, 72, 153),
                new Color(6, 182, 212)
        }, validLabels.size());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Generates a bar chart for basketball per-game stats (Steals, Blocks, Turnovers, Fouls, PPP)
     */
    private byte[] genererGraphiqueBasketballPerGameStats(MesureTemporelle mesure) {
        if (mesure == null || mesure.getDonneesSpecifiques() == null) return null;

        Map<String, Object> ds = mesure.getDonneesSpecifiques();

        String[][] metrics = {
                {"steals_per_game", "Interceptions"},
                {"blocks_per_game", "Contres"},
                {"turnovers_per_game", "Pertes de balle"},
                {"fouls_per_game", "Fautes"},
                {"points_per_possession", "Pts/Possession"}
        };

        DefaultCategoryDataset dataset = new DefaultCategoryDataset();
        List<String> validLabels = new ArrayList<>();

        for (String[] metric : metrics) {
            if (ds.containsKey(metric[0]) && ds.get(metric[0]) != null) {
                double value = ((Number) ds.get(metric[0])).doubleValue();
                dataset.addValue(value, "Stats/Match", metric[1]);
                validLabels.add(metric[1]);
            }
        }

        if (validLabels.isEmpty()) return null;

        JFreeChart chart = ChartFactory.createBarChart(
                null, null, "Valeur", dataset,
                PlotOrientation.VERTICAL, false, false, false
        );

        styleBarChart(chart, new Color[]{
                new Color(59, 130, 246), new Color(239, 68, 68),
                new Color(16, 185, 129), new Color(245, 158, 11),
                new Color(139, 92, 246)
        }, validLabels.size());

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            ChartUtils.writeChartAsPNG(baos, chart, 800, 450);
            return baos.toByteArray();
        } catch (IOException e) {
            e.printStackTrace();
            return null;
        }
    }

    /**
     * Styles a bar chart with consistent look matching other charts
     */
    private void styleBarChart(JFreeChart chart, Color[] colors, int barCount) {
        chart.setBackgroundPaint(Color.WHITE);

        CategoryPlot plot = chart.getCategoryPlot();
        plot.setBackgroundPaint(new Color(248, 250, 252));
        plot.setDomainGridlinePaint(new Color(226, 232, 240));
        plot.setRangeGridlinePaint(new Color(226, 232, 240));
        plot.setOutlineVisible(false);

        CategoryAxis domainAxis = plot.getDomainAxis();
        domainAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        domainAxis.setLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 0));
        domainAxis.setTickLabelPaint(new Color(100, 116, 139));
        domainAxis.setAxisLineVisible(false);
        domainAxis.setTickMarksVisible(false);

        NumberAxis rangeAxis = (NumberAxis) plot.getRangeAxis();
        rangeAxis.setTickLabelFont(new java.awt.Font("Dialog", java.awt.Font.PLAIN, 11));
        rangeAxis.setTickLabelPaint(new Color(100, 116, 139));
        rangeAxis.setAxisLineVisible(false);
        rangeAxis.setTickMarksVisible(false);

        org.jfree.chart.renderer.category.BarRenderer renderer =
                (org.jfree.chart.renderer.category.BarRenderer) plot.getRenderer();
        renderer.setDrawBarOutline(false);
        renderer.setDefaultItemLabelGenerator(new StandardCategoryItemLabelGenerator());
        renderer.setDefaultItemLabelsVisible(true);
        renderer.setDefaultItemLabelFont(new java.awt.Font("Dialog", java.awt.Font.BOLD, 10));

        // Apply bar colors individually
        for (int i = 0; i < barCount; i++) {
            renderer.setSeriesPaint(0, colors[0]);
        }

        renderer.setSeriesPaint(0, colors[0]);
    }

    // ========== EXPORT PDF ==========

    @Override
    public byte[] exporterRapportPDF(String rapportId) {
        Rapport rapport = getRapportById(rapportId);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            Document document = new Document(PageSize.A4, 50, 50, 50, 50);
            PdfWriter writer = PdfWriter.getInstance(document, baos);
            document.open();

            Font titleFont = new Font(Font.FontFamily.HELVETICA, 24, Font.BOLD, new BaseColor(67, 97, 238));
            Font sectionFont = new Font(Font.FontFamily.HELVETICA, 16, Font.BOLD, new BaseColor(30, 43, 60));
            Font subSectionFont = new Font(Font.FontFamily.HELVETICA, 14, Font.BOLD, new BaseColor(71, 85, 105));
            Font normalFont = new Font(Font.FontFamily.HELVETICA, 11, Font.NORMAL, new BaseColor(55, 65, 81));
            Font boldFont = new Font(Font.FontFamily.HELVETICA, 11, Font.BOLD, new BaseColor(30, 43, 60));

            Paragraph title = new Paragraph(rapport.getTitre(), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(20);
            document.add(title);

            Paragraph dateGen = new Paragraph("Généré le : " + dateFormat.format(rapport.getDateGeneration()), normalFont);
            dateGen.setAlignment(Element.ALIGN_RIGHT);
            dateGen.setSpacingAfter(30);
            document.add(dateGen);

            addSection(document, "Informations de l'athlète", sectionFont);
            Map<String, Object> resume = rapport.getResumeAthlete();

            PdfPTable infoTable = new PdfPTable(2);
            infoTable.setWidthPercentage(100);
            infoTable.setSpacingBefore(10);
            infoTable.setSpacingAfter(20);

            addInfoRow(infoTable, "Nom complet:", String.valueOf(resume.get("nom")), boldFont, normalFont);
            addInfoRow(infoTable, "Licence:", String.valueOf(resume.get("licence")), boldFont, normalFont);
            addInfoRow(infoTable, "Âge:", String.valueOf(resume.get("age")) + " ans", boldFont, normalFont);
            addInfoRow(infoTable, "Poste:", String.valueOf(resume.get("poste")), boldFont, normalFont);
            addInfoRow(infoTable, "Catégorie:", String.valueOf(resume.get("categorie")), boldFont, normalFont);
            addInfoRow(infoTable, "Saison:", String.valueOf(resume.get("saison")), boldFont, normalFont);
            document.add(infoTable);

            Paragraph periode = new Paragraph("Période du " + dateOnlyFormat.format(rapport.getDateDebut()) +
                    " au " + dateOnlyFormat.format(rapport.getDateFin()), normalFont);
            periode.setSpacingAfter(20);
            document.add(periode);

            addSection(document, "Statistiques globales", sectionFont);

            PdfPTable statsTable = new PdfPTable(2);
            statsTable.setWidthPercentage(100);
            statsTable.setSpacingBefore(10);
            statsTable.setSpacingAfter(20);

            Map<String, Object> stats = rapport.getStatistiquesGlobales();

            addInfoRow(statsTable, "Nombre de mesures:", String.valueOf(stats.get("nombreMesures")), boldFont, normalFont);
            addInfoRow(statsTable, "Nombre de performances:", String.valueOf(stats.get("nombrePerformances")), boldFont, normalFont);
            addInfoRow(statsTable, "Poids moyen:", String.valueOf(stats.get("poidsMoyen")) + " kg", boldFont, normalFont);
            addInfoRow(statsTable, "IMC moyen:", String.valueOf(stats.get("imcMoyen")), boldFont, normalFont);
            addInfoRow(statsTable, "% MG moyen:", String.valueOf(stats.get("mgMoyen")) + "%", boldFont, normalFont);
            addInfoRow(statsTable, "VMA moyenne:", String.valueOf(stats.get("vmaMoyenne")) + " km/h", boldFont, normalFont);
            addInfoRow(statsTable, "VO2max moyen:", String.valueOf(stats.get("vo2maxMoyen")), boldFont, normalFont);

            if (stats.containsKey("progressionPoids")) {
                double progression = (double) stats.get("progressionPoids");
                String signe = progression > 0 ? "+" : "";
                addInfoRow(statsTable, "Progression poids:", signe + String.valueOf(progression) + "%", boldFont, normalFont);
            }

            document.add(statsTable);

            if (rapport.getGraphiques() != null && !rapport.getGraphiques().isEmpty()) {
                document.newPage();
                addSection(document, "Évolutions et tendances", sectionFont);

                // IMC
                if (rapport.getGraphiques().containsKey("evolutionIMC")) {
                    addSubSection(document, "Évolution de l'IMC", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionIMC"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Masse Grasse
                if (rapport.getGraphiques().containsKey("evolutionMG")) {
                    addSubSection(document, "Évolution de la Masse Grasse", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionMG"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Risque Blessure
                if (rapport.getGraphiques().containsKey("evolutionBlessure")) {
                    addSubSection(document, "Évolution du Risque Blessure", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionBlessure"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // VMA
                if (rapport.getGraphiques().containsKey("evolutionVMA")) {
                    addSubSection(document, "Évolution de la VMA", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionVMA"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // VO2max
                if (rapport.getGraphiques().containsKey("evolutionVO2max")) {
                    addSubSection(document, "Évolution du VO2max", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionVO2max"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Valeur Athlète
                if (rapport.getGraphiques().containsKey("evolutionValeurAthlete")) {
                    addSubSection(document, "Évolution de la Valeur Athlète", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionValeurAthlete"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Plis Cutanés (Swimming)
                if (rapport.getGraphiques().containsKey("evolutionPlis")) {
                    addSubSection(document, "Évolution des Plis Cutanés", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionPlis"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 350);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);

                            Paragraph plisNote = new Paragraph("📈 Évolution des plis cutanés dans le temps (mm)", normalFont);
                            plisNote.setAlignment(Element.ALIGN_CENTER);
                            plisNote.setSpacingAfter(10);
                            document.add(plisNote);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Mensurations (Swimming)
                if (rapport.getGraphiques().containsKey("evolutionMensurations")) {
                    addSubSection(document, "Évolution des Mensurations", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("evolutionMensurations"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 350);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);

                            Paragraph mensNote = new Paragraph("📈 Évolution des mensurations dans le temps (cm)", normalFont);
                            mensNote.setAlignment(Element.ALIGN_CENTER);
                            mensNote.setSpacingAfter(10);
                            document.add(mensNote);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Basketball Shooting
                if (rapport.getGraphiques().containsKey("basketballShooting")) {
                    addSubSection(document, "🏀 Pourcentages de Shoot (Basketball)", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("basketballShooting"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);

                            Paragraph note = new Paragraph("🏀 FG%, 3P%, FT%, True Shooting % (dernière mesure)", normalFont);
                            note.setAlignment(Element.ALIGN_CENTER);
                            note.setSpacingAfter(10);
                            document.add(note);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Basketball Advanced Metrics
                if (rapport.getGraphiques().containsKey("basketballAdvancedMetrics")) {
                    addSubSection(document, "🏀 Métriques Avancées (Basketball)", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("basketballAdvancedMetrics"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);

                            Paragraph note = new Paragraph("🏀 PER, Game Score, Efficiency, Usage Rate, Win Shares, BPM, VORP", normalFont);
                            note.setAlignment(Element.ALIGN_CENTER);
                            note.setSpacingAfter(10);
                            document.add(note);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Basketball Per-Game Stats
                if (rapport.getGraphiques().containsKey("basketballPerGameStats")) {
                    addSubSection(document, "🏀 Statistiques par Match (Basketball)", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("basketballPerGameStats"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(520, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);

                            Paragraph note = new Paragraph("🏀 Interceptions, Contres, Pertes de balle, Fautes, Points/Possession", normalFont);
                            note.setAlignment(Element.ALIGN_CENTER);
                            note.setSpacingAfter(10);
                            document.add(note);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }

                // Distribution
                if (rapport.getGraphiques().containsKey("distributionMesures")) {
                    addSubSection(document, "Distribution des mesures", subSectionFont);
                    byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get("distributionMesures"));
                    if (graphData != null && graphData.length > 0) {
                        try {
                            Image img = Image.getInstance(graphData);
                            img.scaleToFit(450, 300);
                            img.setAlignment(Element.ALIGN_CENTER);
                            img.setSpacingBefore(10);
                            img.setSpacingAfter(20);
                            document.add(img);
                        } catch (Exception e) {
                            e.printStackTrace();
                        }
                    }
                }
            }

            if (rapport.getDernieresMesures() != null && !rapport.getDernieresMesures().isEmpty()) {
                document.newPage();
                addSection(document, "Dernières mesures", sectionFont);

                PdfPTable mesuresTable = new PdfPTable(5);
                mesuresTable.setWidthPercentage(100);
                mesuresTable.setSpacingBefore(10);
                mesuresTable.setSpacingAfter(20);

                addCell(mesuresTable, "Date", boldFont, true);
                addCell(mesuresTable, "Type", boldFont, true);
                addCell(mesuresTable, "Poids (kg)", boldFont, true);
                addCell(mesuresTable, "IMC", boldFont, true);
                addCell(mesuresTable, "% MG", boldFont, true);

                for (Map<String, Object> m : rapport.getDernieresMesures()) {
                    addCell(mesuresTable, String.valueOf(m.get("date")), normalFont, false);
                    addCell(mesuresTable, String.valueOf(m.get("type")), normalFont, false);
                    addCell(mesuresTable, m.get("poids") != null ? String.valueOf(m.get("poids")) : "-", normalFont, false);
                    addCell(mesuresTable, m.get("imc") != null ? String.valueOf(m.get("imc")) : "-", normalFont, false);
                    addCell(mesuresTable, m.get("pourcentageMG") != null ? String.valueOf(m.get("pourcentageMG")) : "-", normalFont, false);
                }

                document.add(mesuresTable);
            }

            if (rapport.getDernieresPerformances() != null && !rapport.getDernieresPerformances().isEmpty()) {
                document.newPage();
                addSection(document, "Dernières performances", sectionFont);

                PdfPTable perfTable = new PdfPTable(7);
                perfTable.setWidthPercentage(100);
                perfTable.setSpacingBefore(10);
                perfTable.setSpacingAfter(20);

                addCell(perfTable, "Date", boldFont, true);
                addCell(perfTable, "Vitesse", boldFont, true);
                addCell(perfTable, "Endurance", boldFont, true);
                addCell(perfTable, "Force", boldFont, true);
                addCell(perfTable, "VMA", boldFont, true);
                addCell(perfTable, "VO2max", boldFont, true);
                addCell(perfTable, "Yo-Yo", boldFont, true);

                for (Map<String, Object> p : rapport.getDernieresPerformances()) {
                    addCell(perfTable, String.valueOf(p.get("date")), normalFont, false);
                    addCell(perfTable, p.get("vitesse") != null ? String.valueOf(p.get("vitesse")) : "-", normalFont, false);
                    addCell(perfTable, p.get("endurance") != null ? String.valueOf(p.get("endurance")) : "-", normalFont, false);
                    addCell(perfTable, p.get("force") != null ? String.valueOf(p.get("force")) : "-", normalFont, false);

                    @SuppressWarnings("unchecked")
                    Map<String, Object> indicateurs = (Map<String, Object>) p.get("indicateursSpecifiques");
                    if (indicateurs != null) {
                        addCell(perfTable, indicateurs.get("vma") != null ? String.valueOf(indicateurs.get("vma")) : "-", normalFont, false);
                        addCell(perfTable, indicateurs.get("vo2max") != null ? String.valueOf(indicateurs.get("vo2max")) : "-", normalFont, false);
                        addCell(perfTable, indicateurs.get("distance_yo_yo") != null ? String.valueOf(indicateurs.get("distance_yo_yo")) : "-", normalFont, false);
                    } else {
                        addCell(perfTable, "-", normalFont, false);
                        addCell(perfTable, "-", normalFont, false);
                        addCell(perfTable, "-", normalFont, false);
                    }
                }

                document.add(perfTable);
            }

            if (rapport.getConseilsActifs() != null && !rapport.getConseilsActifs().isEmpty()) {
                document.newPage();
                addSection(document, "Conseils personnalisés", sectionFont);

                for (Map<String, Object> c : rapport.getConseilsActifs()) {
                    String priorite = String.valueOf(c.get("priorite"));
                    BaseColor prioriteColor = getPrioriteColor(priorite);

                    PdfPTable conseilTable = new PdfPTable(1);
                    conseilTable.setWidthPercentage(100);
                    conseilTable.setSpacingBefore(5);
                    conseilTable.setSpacingAfter(5);

                    PdfPCell cell = new PdfPCell();
                    cell.setPadding(10);
                    cell.setBorder(Rectangle.LEFT);
                    cell.setBorderWidthLeft(5);
                    cell.setBorderColorLeft(prioriteColor);
                    cell.setBackgroundColor(new BaseColor(249, 250, 251));

                    Paragraph conseilPara = new Paragraph();
                    conseilPara.add(new Chunk("[" + priorite + "] ", boldFont));
                    conseilPara.add(new Chunk(String.valueOf(c.get("categorie")) + " : ", subSectionFont));
                    conseilPara.add(new Chunk(String.valueOf(c.get("conseil")), normalFont));

                    cell.addElement(conseilPara);
                    conseilTable.addCell(cell);
                    document.add(conseilTable);
                }
            }

            document.close();
            return baos.toByteArray();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erreur lors de la génération du PDF", e);
        }
    }

    // ========== MÉTHODES POUR WORD ==========

    @Override
    public byte[] exporterRapportWord(String rapportId) {
        Rapport rapport = getRapportById(rapportId);

        try (ByteArrayOutputStream baos = new ByteArrayOutputStream()) {
            XWPFDocument document = new XWPFDocument();

            XWPFParagraph titlePara = document.createParagraph();
            titlePara.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun titleRun = titlePara.createRun();
            titleRun.setFontSize(24);
            titleRun.setBold(true);
            titleRun.setColor("4361EE");
            titleRun.setText(rapport.getTitre());
            titleRun.addBreak();
            titleRun.addBreak();

            XWPFParagraph datePara = document.createParagraph();
            datePara.setAlignment(ParagraphAlignment.RIGHT);
            XWPFRun dateRun = datePara.createRun();
            dateRun.setFontSize(11);
            dateRun.setText("Généré le : " + dateFormat.format(rapport.getDateGeneration()));
            dateRun.addBreak();
            dateRun.addBreak();

            addWordSection(document, "Informations de l'athlète", 16);

            Map<String, Object> resume = rapport.getResumeAthlete();
            if (resume != null) {
                XWPFTable infoTable = document.createTable(8, 2);
                infoTable.setWidth("100%");

                addWordTableRow(infoTable, 0, "Nom complet:", String.valueOf(resume.get("nom")));
                addWordTableRow(infoTable, 1, "Licence:", String.valueOf(resume.get("licence")));
                addWordTableRow(infoTable, 2, "Âge:", String.valueOf(resume.get("age")) + " ans");
                addWordTableRow(infoTable, 3, "Poste:", String.valueOf(resume.get("poste")));
                addWordTableRow(infoTable, 4, "Catégorie:", String.valueOf(resume.get("categorie")));
                addWordTableRow(infoTable, 5, "Saison:", String.valueOf(resume.get("saison")));
                addWordTableRow(infoTable, 6, "Spécialité:", String.valueOf(resume.get("specialite")));
                addWordTableRow(infoTable, 7, "Email:", String.valueOf(resume.get("email")));
            }

            XWPFParagraph periodePara = document.createParagraph();
            XWPFRun periodeRun = periodePara.createRun();
            periodeRun.setFontSize(11);
            periodeRun.setText("Période du " + dateOnlyFormat.format(rapport.getDateDebut()) +
                    " au " + dateOnlyFormat.format(rapport.getDateFin()));
            periodeRun.addBreak();
            periodeRun.addBreak();

            addWordSection(document, "Statistiques globales", 16);

            Map<String, Object> stats = rapport.getStatistiquesGlobales();
            if (stats != null) {
                XWPFTable statsTable = document.createTable(10, 2);
                statsTable.setWidth("100%");

                addWordTableRow(statsTable, 0, "Nombre de mesures:", String.valueOf(stats.get("nombreMesures")));
                addWordTableRow(statsTable, 1, "Nombre de performances:", String.valueOf(stats.get("nombrePerformances")));
                addWordTableRow(statsTable, 2, "Poids moyen:", String.valueOf(stats.get("poidsMoyen")) + " kg");
                addWordTableRow(statsTable, 3, "IMC moyen:", String.valueOf(stats.get("imcMoyen")));
                addWordTableRow(statsTable, 4, "% MG moyen:", String.valueOf(stats.get("mgMoyen")) + "%");
                addWordTableRow(statsTable, 5, "VMA moyenne:", String.valueOf(stats.get("vmaMoyenne")) + " km/h");
                addWordTableRow(statsTable, 6, "VO2max moyen:", String.valueOf(stats.get("vo2maxMoyen")));

                if (stats.containsKey("valeurAthleteMoyen")) {
                    addWordTableRow(statsTable, 7, "Valeur Athlète moyenne:", String.valueOf(stats.get("valeurAthleteMoyen")) + "/100");
                }
                if (stats.containsKey("blessureMoyen")) {
                    addWordTableRow(statsTable, 8, "Risque blessure moyen:", String.valueOf(stats.get("blessureMoyen")) + "%");
                }
                if (stats.containsKey("progressionPoids")) {
                    double progression = (double) stats.get("progressionPoids");
                    String signe = progression > 0 ? "+" : "";
                    addWordTableRow(statsTable, 9, "Progression poids:", signe + String.valueOf(progression) + "%");
                }
            }

            if (rapport.getGraphiques() != null && !rapport.getGraphiques().isEmpty()) {
                addWordSection(document, "Évolutions et tendances", 16);

                // Helper to add chart image
                java.util.function.BiConsumer<String, String> addChart = (key, title) -> {
                    if (rapport.getGraphiques().containsKey(key)) {
                        addWordSubSection(document, title, 14);
                        byte[] graphData = getGraphiqueBytes(rapport.getGraphiques().get(key));
                        if (graphData != null && graphData.length > 0) {
                            addImageToWord(document, graphData);
                        }
                    }
                };

                addChart.accept("evolutionIMC", "Évolution de l'IMC");
                addChart.accept("evolutionMG", "Évolution de la Masse Grasse");
                addChart.accept("evolutionBlessure", "Évolution du Risque Blessure");
                addChart.accept("evolutionVMA", "Évolution de la VMA");
                addChart.accept("evolutionVO2max", "Évolution du VO2max");
                addChart.accept("evolutionValeurAthlete", "Évolution de la Valeur Athlète");
                addChart.accept("evolutionPlis", "Évolution des Plis Cutanés");
                addChart.accept("evolutionMensurations", "Évolution des Mensurations");

                // Basketball charts
                addChart.accept("basketballShooting", "🏀 Pourcentages de Shoot");
                addChart.accept("basketballAdvancedMetrics", "🏀 Métriques Avancées");
                addChart.accept("basketballPerGameStats", "🏀 Statistiques par Match");
                addChart.accept("distributionMesures", "Distribution des types de mesures");
            }

            if (rapport.getDernieresMesures() != null && !rapport.getDernieresMesures().isEmpty()) {
                addWordSection(document, "Dernières mesures", 16);

                XWPFTable mesuresTable = document.createTable(rapport.getDernieresMesures().size() + 1, 7);
                mesuresTable.setWidth("100%");

                String[] headers = {"Date", "Type", "Poids (kg)", "IMC", "% MG", "Valeur Athlète", "Risque Blessure"};
                for (int i = 0; i < headers.length; i++) {
                    XWPFParagraph cellPara = mesuresTable.getRow(0).getCell(i).addParagraph();
                    cellPara.setAlignment(ParagraphAlignment.CENTER);
                    XWPFRun run = cellPara.createRun();
                    run.setBold(true);
                    run.setFontSize(11);
                    run.setText(headers[i]);
                    mesuresTable.getRow(0).getCell(i).setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
                }

                int rowIdx = 1;
                for (Map<String, Object> m : rapport.getDernieresMesures()) {
                    XWPFTableRow row = mesuresTable.getRow(rowIdx);
                    if (row == null) {
                        row = mesuresTable.createRow();
                    }
                    addWordTableCell(row, 0, String.valueOf(m.get("date")));
                    addWordTableCell(row, 1, String.valueOf(m.get("type")));
                    addWordTableCell(row, 2, m.get("poids") != null ? String.valueOf(m.get("poids")) : "-");
                    addWordTableCell(row, 3, m.get("imc") != null ? String.valueOf(m.get("imc")) : "-");
                    addWordTableCell(row, 4, m.get("pourcentageMG") != null ? String.valueOf(m.get("pourcentageMG")) : "-");

                    @SuppressWarnings("unchecked")
                    Map<String, Object> donneesSpec = (Map<String, Object>) m.get("donneesSpecifiques");
                    if (donneesSpec != null) {
                        addWordTableCell(row, 5, donneesSpec.get("valeur_athlete") != null ? String.valueOf(donneesSpec.get("valeur_athlete")) : "-");
                        addWordTableCell(row, 6, donneesSpec.get("pourcentage_blessure") != null ? String.valueOf(donneesSpec.get("pourcentage_blessure")) + "%" : "-");
                    } else {
                        addWordTableCell(row, 5, "-");
                        addWordTableCell(row, 6, "-");
                    }
                    rowIdx++;
                }
            }

            if (rapport.getDernieresPerformances() != null && !rapport.getDernieresPerformances().isEmpty()) {
                addWordSection(document, "Dernières performances", 16);

                XWPFTable perfTable = document.createTable(rapport.getDernieresPerformances().size() + 1, 7);
                perfTable.setWidth("100%");

                String[] perfHeaders = {"Date", "Vitesse", "Endurance", "Force", "VMA (km/h)", "VO2max", "Yo-Yo (m)"};
                for (int i = 0; i < perfHeaders.length; i++) {
                    XWPFParagraph cellPara = perfTable.getRow(0).getCell(i).addParagraph();
                    cellPara.setAlignment(ParagraphAlignment.CENTER);
                    XWPFRun run = cellPara.createRun();
                    run.setBold(true);
                    run.setFontSize(11);
                    run.setText(perfHeaders[i]);
                    perfTable.getRow(0).getCell(i).setVerticalAlignment(XWPFTableCell.XWPFVertAlign.CENTER);
                }

                int rowIdx = 1;
                for (Map<String, Object> p : rapport.getDernieresPerformances()) {
                    XWPFTableRow row = perfTable.getRow(rowIdx);
                    if (row == null) {
                        row = perfTable.createRow();
                    }
                    addWordTableCell(row, 0, String.valueOf(p.get("date")));
                    addWordTableCell(row, 1, p.get("vitesse") != null ? String.valueOf(p.get("vitesse")) : "-");
                    addWordTableCell(row, 2, p.get("endurance") != null ? String.valueOf(p.get("endurance")) : "-");
                    addWordTableCell(row, 3, p.get("force") != null ? String.valueOf(p.get("force")) : "-");

                    @SuppressWarnings("unchecked")
                    Map<String, Object> indicateurs = (Map<String, Object>) p.get("indicateursSpecifiques");
                    if (indicateurs != null) {
                        addWordTableCell(row, 4, indicateurs.get("vma") != null ? String.valueOf(indicateurs.get("vma")) : "-");
                        addWordTableCell(row, 5, indicateurs.get("vo2max") != null ? String.valueOf(indicateurs.get("vo2max")) : "-");
                        addWordTableCell(row, 6, indicateurs.get("distance_yo_yo") != null ? String.valueOf(indicateurs.get("distance_yo_yo")) : "-");
                    } else {
                        addWordTableCell(row, 4, "-");
                        addWordTableCell(row, 5, "-");
                        addWordTableCell(row, 6, "-");
                    }
                    rowIdx++;
                }
            }

            if (rapport.getConseilsActifs() != null && !rapport.getConseilsActifs().isEmpty()) {
                addWordSection(document, "Conseils personnalisés", 16);

                for (Map<String, Object> c : rapport.getConseilsActifs()) {
                    String priorite = String.valueOf(c.get("priorite"));
                    String prioriteColor = getPrioriteHexColor(priorite);

                    XWPFParagraph conseilPara = document.createParagraph();
                    conseilPara.setIndentationLeft(500);
                    XWPFRun run = conseilPara.createRun();
                    run.setFontSize(11);
                    run.setColor(prioriteColor);
                    run.setText("[" + priorite + "] " + String.valueOf(c.get("categorie")) + " : " + String.valueOf(c.get("conseil")));

                    XWPFParagraph spacePara = document.createParagraph();
                    spacePara.createRun().addBreak();
                }
            }

            document.write(baos);
            return baos.toByteArray();

        } catch (Exception e) {
            e.printStackTrace();
            throw new RuntimeException("Erreur lors de la génération du document Word", e);
        }
    }

    // ========== MÉTHODES AUXILIAIRES ==========

    private void addWordSection(XWPFDocument document, String title, int fontSize) {
        XWPFParagraph para = document.createParagraph();
        para.setSpacingBefore(300);
        XWPFRun run = para.createRun();
        run.setFontSize(fontSize);
        run.setBold(true);
        run.setColor("1E2B3C");
        run.setText(title);
        run.addBreak();
        run.addBreak();
    }

    private void addWordSubSection(XWPFDocument document, String title, int fontSize) {
        XWPFParagraph para = document.createParagraph();
        para.setSpacingBefore(200);
        XWPFRun run = para.createRun();
        run.setFontSize(fontSize);
        run.setBold(true);
        run.setColor("475569");
        run.setText(title);
        run.addBreak();
    }

    private void addWordTableRow(XWPFTable table, int rowIndex, String label, String value) {
        XWPFTableRow row = table.getRow(rowIndex);
        if (row == null) {
            row = table.createRow();
        }

        XWPFTableCell labelCell = row.getCell(0);
        if (labelCell == null) {
            labelCell = row.addNewTableCell();
        }
        XWPFParagraph labelPara = labelCell.addParagraph();
        XWPFRun labelRun = labelPara.createRun();
        labelRun.setBold(true);
        labelRun.setFontSize(11);
        labelRun.setText(label);

        XWPFTableCell valueCell = row.getCell(1);
        if (valueCell == null) {
            valueCell = row.addNewTableCell();
        }
        XWPFParagraph valuePara = valueCell.addParagraph();
        XWPFRun valueRun = valuePara.createRun();
        valueRun.setFontSize(11);
        valueRun.setText(value);
    }

    private void addWordTableCell(XWPFTableRow row, int colIndex, String value) {
        XWPFTableCell cell = row.getCell(colIndex);
        if (cell == null) {
            cell = row.addNewTableCell();
        }
        XWPFParagraph para = cell.addParagraph();
        XWPFRun run = para.createRun();
        run.setFontSize(10);
        run.setText(value);
    }

    private void addImageToWord(XWPFDocument document, byte[] imageData) {
        try {
            XWPFParagraph imagePara = document.createParagraph();
            imagePara.setAlignment(ParagraphAlignment.CENTER);
            XWPFRun imageRun = imagePara.createRun();

            int format = XWPFDocument.PICTURE_TYPE_PNG;
            imageRun.addPicture(new ByteArrayInputStream(imageData), format, "image.png",
                    Units.toEMU(550), Units.toEMU(350));
            imageRun.addBreak();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private String getPrioriteHexColor(String priorite) {
        switch (priorite.toLowerCase()) {
            case "haute":
            case "élevée":
                return "EF4444";
            case "moyenne":
                return "F59E0B";
            default:
                return "10B981";
        }
    }

    private byte[] getGraphiqueBytes(Object obj) {
        if (obj == null) return null;
        if (obj instanceof byte[]) return (byte[]) obj;
        if (obj instanceof Binary) return ((Binary) obj).getData();
        try {
            if (obj instanceof String) {
                return Base64.getDecoder().decode((String) obj);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return null;
    }

    private BaseColor getPrioriteColor(String priorite) {
        switch (priorite.toLowerCase()) {
            case "haute": return new BaseColor(239, 68, 68);
            case "moyenne": return new BaseColor(245, 158, 11);
            default: return new BaseColor(16, 185, 129);
        }
    }

    private void addSection(Document document, String title, Font font) throws DocumentException {
        Paragraph section = new Paragraph(title, font);
        section.setSpacingBefore(15);
        section.setSpacingAfter(5);
        document.add(section);

        PdfPTable line = new PdfPTable(1);
        line.setWidthPercentage(100);
        line.setSpacingAfter(10);
        PdfPCell cell = new PdfPCell();
        cell.setBorder(Rectangle.BOTTOM);
        cell.setBorderColorBottom(new BaseColor(67, 97, 238));
        cell.setBorderWidthBottom(1f);
        cell.setFixedHeight(2f);
        line.addCell(cell);
        document.add(line);
    }

    private void addSubSection(Document document, String title, Font font) throws DocumentException {
        Paragraph section = new Paragraph(title, font);
        section.setSpacingBefore(10);
        section.setSpacingAfter(5);
        document.add(section);
    }

    private void addInfoRow(PdfPTable table, String label, String value, Font labelFont, Font valueFont) {
        PdfPCell labelCell = new PdfPCell(new Phrase(label, labelFont));
        labelCell.setBorder(Rectangle.NO_BORDER);
        labelCell.setPadding(5);
        table.addCell(labelCell);

        PdfPCell valueCell = new PdfPCell(new Phrase(value, valueFont));
        valueCell.setBorder(Rectangle.NO_BORDER);
        valueCell.setPadding(5);
        table.addCell(valueCell);
    }

    private void addCell(PdfPTable table, String content, Font font, boolean isHeader) {
        PdfPCell cell = new PdfPCell(new Phrase(content, font));
        cell.setPadding(8);
        if (isHeader) {
            cell.setBackgroundColor(new BaseColor(243, 244, 246));
            cell.setBorder(Rectangle.BOX);
            cell.setBorderColor(new BaseColor(229, 231, 235));
        } else {
            cell.setBorder(Rectangle.NO_BORDER);
        }
        table.addCell(cell);
    }

    @Override
    public Rapport getRapportById(String id) {
        return rapportRepo.findById(id)
                .orElseThrow(() -> new RuntimeException("Rapport not found"));
    }

    @Override
    public List<Rapport> getRapportsByAthleteId(String athleteId) {
        return rapportRepo.findByAthlete_IdOrderByDateGenerationDesc(athleteId);
    }

    @Override
    public void deleteRapport(String id) {
        rapportRepo.deleteById(id);
    }
}
"""
Model Performance Evaluation Script
Generates: Confusion Matrix, Classification Report, Q-Q Plot,
Residual Plots, Predicted vs Actual, Bland-Altman, and more.
Run: python evaluate_models.py
"""
import numpy as np
import matplotlib
matplotlib.use('Agg')
import matplotlib.pyplot as plt
import scipy.stats as stats
from sklearn.metrics import (
    mean_absolute_error, mean_squared_error, r2_score,
    confusion_matrix, classification_report, ConfusionMatrixDisplay
)
import os, sys, warnings
warnings.filterwarnings('ignore')

sys.path.insert(0, os.path.dirname(__file__))
from models.anthropometric_model import AnthropometricModel
from models.performance_model import PerformanceModel
from services.advanced_recommender import AdvancedRecommender

OUT = os.path.join(os.path.dirname(__file__), "evaluation_results")
os.makedirs(OUT, exist_ok=True)

plt.rcParams.update({'figure.dpi': 150, 'font.size': 10, 'figure.facecolor': '#1a1a2e'})
COLORS = ['#e94560', '#0f3460', '#16213e', '#533483', '#e94560', '#00b4d8']

# ─── TEST DATA ───
MG_TEST = [
    {"age":22,"plis":[8,12,10,9],"sport":"football","sexe":"M","real":10.5},
    {"age":25,"plis":[15,18,16,14],"sport":"football","sexe":"M","real":14.2},
    {"age":19,"plis":[6,8,7,6],"sport":"basketball","sexe":"M","real":8.5},
    {"age":28,"plis":[20,22,19,18],"sport":"natation","sexe":"M","real":16.8},
    {"age":24,"plis":[10,14,11,10],"sport":"football","sexe":"M","real":11.5},
    {"age":21,"plis":[5,7,6,5],"sport":"basketball","sexe":"M","real":7.8},
    {"age":30,"plis":[18,20,17,16],"sport":"football","sexe":"M","real":15.5},
    {"age":26,"plis":[12,15,13,11],"sport":"natation","sexe":"M","real":12.5},
    {"age":23,"plis":[7,10,8,7],"sport":"football","sexe":"M","real":9.8},
    {"age":27,"plis":[14,16,13,12],"sport":"basketball","sexe":"M","real":13.5},
    {"age":20,"plis":[9,11,10,8],"sport":"football","sexe":"M","real":10.0},
    {"age":29,"plis":[16,19,15,14],"sport":"natation","sexe":"M","real":14.8},
    {"age":18,"plis":[7,9,8,7],"sport":"football","sexe":"M","real":9.2},
    {"age":31,"plis":[22,25,21,20],"sport":"football","sexe":"M","real":18.0},
    {"age":22,"plis":[11,13,12,10],"sport":"basketball","sexe":"M","real":11.8},
]

VMA_TEST = [
    {"distance":2000,"poste":"Milieu","niveau":"professionnel","age":24,"real":18.5},
    {"distance":1800,"poste":"Attaquant","niveau":"national","age":26,"real":17.2},
    {"distance":1600,"poste":"Défenseur","niveau":"amateur","age":28,"real":15.8},
    {"distance":2200,"poste":"Milieu","niveau":"international","age":23,"real":19.5},
    {"distance":1500,"poste":"Gardien","niveau":"amateur","age":30,"real":14.5},
    {"distance":1900,"poste":"Ailier","niveau":"national","age":25,"real":17.5},
    {"distance":2100,"poste":"Milieu défensif","niveau":"professionnel","age":27,"real":18.0},
    {"distance":1700,"poste":"Latéral","niveau":"national","age":24,"real":16.5},
    {"distance":1400,"poste":"Gardien","niveau":"amateur","age":32,"real":13.8},
    {"distance":2300,"poste":"Milieu","niveau":"international","age":22,"real":20.0},
]

VO2_TEST = [
    {"distance":2000,"age":24,"poste":"Milieu","sport":"football","real":55.0},
    {"distance":1800,"age":26,"poste":"Attaquant","sport":"football","real":52.0},
    {"distance":1600,"age":28,"poste":"Défenseur","sport":"football","real":49.0},
    {"distance":2200,"age":23,"poste":"Milieu","sport":"football","real":57.0},
    {"distance":2100,"age":25,"poste":"Milieu offensif","sport":"football","real":56.0},
    {"distance":1900,"age":27,"poste":"Ailier","sport":"football","real":53.5},
    {"distance":1700,"age":29,"poste":"Défenseur","sport":"football","real":50.5},
    {"distance":1500,"age":31,"poste":"Gardien","sport":"football","real":47.0},
    {"distance":2400,"age":22,"poste":"Milieu","sport":"football","real":59.0},
    {"distance":1300,"age":33,"poste":"Défenseur","sport":"football","real":44.5},
]

REC_TEST = [
    {"imc":28,"pourcentage_mg":18,"vma":13,"vo2max":42,"poste":"Attaquant","sport":"football","expected":"Haute"},
    {"imc":19,"pourcentage_mg":9,"vma":17,"vo2max":52,"poste":"Milieu","sport":"football","expected":"Moyenne"},
    {"imc":30,"pourcentage_mg":22,"poste":"Pivot","sport":"basketball","per":8,"points_par_match":6,"expected":"Haute"},
    {"imc":22,"pourcentage_mg":14,"temps_100m":65,"volume_km_semaine":20,"sport":"natation","expected":"Moyenne"},
    {"imc":24,"pourcentage_mg":12,"vma":15,"vo2max":48,"poste":"Défenseur","sport":"football","expected":"Moyenne"},
    {"imc":26,"pourcentage_mg":16,"poste":"Ailier","sport":"basketball","per":12,"points_par_match":10,"expected":"Haute"},
    {"imc":20,"pourcentage_mg":10,"temps_100m":58,"volume_km_semaine":30,"sport":"natation","expected":"Moyenne"},
    {"imc":32,"pourcentage_mg":25,"vma":11,"vo2max":38,"poste":"Gardien","sport":"football","expected":"Haute"},
    {"imc":21,"pourcentage_mg":11,"vma":18,"vo2max":56,"poste":"Milieu","sport":"football","expected":"Basse"},
    {"imc":23,"pourcentage_mg":13,"vma":16,"vo2max":50,"poste":"Attaquant","sport":"football","expected":"Moyenne"},
]


def mg_to_cat(mg):
    if mg < 10: return "Faible"
    elif mg <= 15: return "Optimal"
    else: return "Élevé"


def priority_label(recs):
    if any(r.get("priorite") == "Haute" for r in recs): return "Haute"
    elif any(r.get("priorite") == "Moyenne" for r in recs): return "Moyenne"
    return "Basse"


def dark_ax(ax, title=""):
    ax.set_facecolor('#16213e')
    ax.set_title(title, color='white', fontsize=12, fontweight='bold', pad=10)
    ax.tick_params(colors='white')
    for s in ax.spines.values(): s.set_color('#533483')
    ax.xaxis.label.set_color('white')
    ax.yaxis.label.set_color('white')


def eval_regression(name, real, pred, unit=""):
    """Generate full regression diagnostics."""
    real, pred = np.array(real), np.array(pred)
    residuals = real - pred
    mae = mean_absolute_error(real, pred)
    rmse = np.sqrt(mean_squared_error(real, pred))
    r2 = r2_score(real, pred)
    mape = np.mean(np.abs(residuals / np.where(real == 0, 1, real))) * 100

    print(f"\n{'='*50}")
    print(f"  {name}")
    print(f"{'='*50}")
    print(f"  MAE  : {mae:.3f} {unit}")
    print(f"  RMSE : {rmse:.3f} {unit}")
    print(f"  R²   : {r2:.4f}")
    print(f"  MAPE : {mape:.1f}%")
    print(f"  N    : {len(real)}")

    fig, axes = plt.subplots(2, 2, figsize=(12, 10))
    fig.suptitle(f'{name} — Performance Diagnostics', color='white', fontsize=14, fontweight='bold')
    fig.patch.set_facecolor('#1a1a2e')

    # 1. Predicted vs Actual
    ax = axes[0, 0]
    dark_ax(ax, 'Predicted vs Actual')
    ax.scatter(real, pred, c=COLORS[0], edgecolors='white', linewidth=0.5, s=80, alpha=0.85, zorder=3)
    lims = [min(real.min(), pred.min()) - 1, max(real.max(), pred.max()) + 1]
    ax.plot(lims, lims, '--', color='#00b4d8', linewidth=2, label='Perfect', zorder=2)
    z = np.polyfit(real, pred, 1)
    p = np.poly1d(z)
    ax.plot(sorted(real), p(sorted(real)), '-', color=COLORS[4], linewidth=2, label=f'Fit (R²={r2:.3f})', zorder=2)
    ax.set_xlabel(f'Actual {unit}')
    ax.set_ylabel(f'Predicted {unit}')
    ax.legend(facecolor='#16213e', edgecolor='#533483', labelcolor='white')

    # 2. Residuals
    ax = axes[0, 1]
    dark_ax(ax, 'Residual Plot')
    ax.scatter(pred, residuals, c=COLORS[3], edgecolors='white', linewidth=0.5, s=80, alpha=0.85, zorder=3)
    ax.axhline(y=0, color='#00b4d8', linestyle='--', linewidth=2, zorder=2)
    ax.axhline(y=np.std(residuals)*2, color=COLORS[0], linestyle=':', alpha=0.6, zorder=2)
    ax.axhline(y=-np.std(residuals)*2, color=COLORS[0], linestyle=':', alpha=0.6, zorder=2)
    ax.set_xlabel(f'Predicted {unit}')
    ax.set_ylabel('Residual')

    # 3. Q-Q Plot
    ax = axes[1, 0]
    dark_ax(ax, 'Q-Q Plot (Normality of Residuals)')
    (osm, osr), (slope, intercept, r_val) = stats.probplot(residuals, dist="norm")
    ax.scatter(osm, osr, c=COLORS[0], edgecolors='white', linewidth=0.5, s=80, alpha=0.85, zorder=3)
    line_x = np.array([osm.min(), osm.max()])
    ax.plot(line_x, intercept + slope * line_x, '--', color='#00b4d8', linewidth=2, zorder=2)
    ax.set_xlabel('Theoretical Quantiles')
    ax.set_ylabel('Ordered Residuals')
    shapiro_stat, shapiro_p = stats.shapiro(residuals) if len(residuals) >= 3 else (0, 0)
    ax.text(0.05, 0.92, f'Shapiro p={shapiro_p:.4f}', transform=ax.transAxes, color='#00b4d8', fontsize=9)

    # 4. Residual Distribution
    ax = axes[1, 1]
    dark_ax(ax, 'Residual Distribution')
    ax.hist(residuals, bins=max(5, len(residuals)//2), color=COLORS[0], edgecolor='white', alpha=0.8, zorder=3)
    ax.axvline(x=0, color='#00b4d8', linestyle='--', linewidth=2, zorder=2)
    ax.axvline(x=np.mean(residuals), color=COLORS[3], linestyle='-', linewidth=2, label=f'Mean={np.mean(residuals):.2f}', zorder=2)
    ax.set_xlabel('Residual Value')
    ax.set_ylabel('Frequency')
    ax.legend(facecolor='#16213e', edgecolor='#533483', labelcolor='white')

    plt.tight_layout()
    path = os.path.join(OUT, f"{name.lower().replace(' ', '_').replace('%', 'pct')}_diagnostics.png")
    plt.savefig(path, bbox_inches='tight')
    plt.close()
    print(f"  Saved: {path}")
    return {"mae": mae, "rmse": rmse, "r2": r2, "mape": mape}


def eval_classification(name, y_true, y_pred, labels):
    """Generate confusion matrix & classification report."""
    print(f"\n{'='*50}")
    print(f"  {name} — Classification")
    print(f"{'='*50}")

    report = classification_report(y_true, y_pred, labels=labels, zero_division=0)
    print(report)

    cm = confusion_matrix(y_true, y_pred, labels=labels)
    fig, ax = plt.subplots(figsize=(8, 6))
    fig.patch.set_facecolor('#1a1a2e')
    dark_ax(ax, f'{name} — Confusion Matrix')
    disp = ConfusionMatrixDisplay(cm, display_labels=labels)
    disp.plot(ax=ax, cmap='magma', colorbar=True)
    ax.set_xlabel('Predicted', color='white')
    ax.set_ylabel('Actual', color='white')
    plt.tight_layout()
    path = os.path.join(OUT, f"{name.lower().replace(' ', '_')}_confusion.png")
    plt.savefig(path, bbox_inches='tight')
    plt.close()
    print(f"  Saved: {path}")

    # Save text report
    rpath = os.path.join(OUT, f"{name.lower().replace(' ', '_')}_report.txt")
    with open(rpath, 'w', encoding='utf-8') as f:
        f.write(f"{name} — Classification Report\n{'='*50}\n{report}\n")
    print(f"  Saved: {rpath}")


def eval_bland_altman(name, real, pred, unit=""):
    """Bland-Altman agreement plot."""
    real, pred = np.array(real), np.array(pred)
    mean_vals = (real + pred) / 2
    diff_vals = real - pred
    md = np.mean(diff_vals)
    sd = np.std(diff_vals)

    fig, ax = plt.subplots(figsize=(8, 6))
    fig.patch.set_facecolor('#1a1a2e')
    dark_ax(ax, f'{name} — Bland-Altman Plot')
    ax.scatter(mean_vals, diff_vals, c=COLORS[0], edgecolors='white', linewidth=0.5, s=80, alpha=0.85, zorder=3)
    ax.axhline(md, color='#00b4d8', linestyle='-', linewidth=2, label=f'Mean diff: {md:.2f}', zorder=2)
    ax.axhline(md + 1.96*sd, color=COLORS[3], linestyle='--', linewidth=1.5, label=f'+1.96 SD: {md+1.96*sd:.2f}', zorder=2)
    ax.axhline(md - 1.96*sd, color=COLORS[3], linestyle='--', linewidth=1.5, label=f'-1.96 SD: {md-1.96*sd:.2f}', zorder=2)
    ax.fill_between(ax.get_xlim(), md-1.96*sd, md+1.96*sd, alpha=0.1, color=COLORS[3])
    ax.set_xlabel(f'Mean of Actual & Predicted {unit}')
    ax.set_ylabel(f'Difference (Actual - Predicted) {unit}')
    ax.legend(facecolor='#16213e', edgecolor='#533483', labelcolor='white', fontsize=8)
    plt.tight_layout()
    path = os.path.join(OUT, f"{name.lower().replace(' ', '_').replace('%', 'pct')}_bland_altman.png")
    plt.savefig(path, bbox_inches='tight')
    plt.close()
    print(f"  Saved: {path}")


def main():
    print("\n" + "█"*60)
    print("  MODEL PERFORMANCE EVALUATION")
    print("█"*60)

    anthro = AnthropometricModel()
    perf = PerformanceModel()
    recommender = AdvancedRecommender()

    all_metrics = {}

    # ═══ 1. Body Fat (%MG) ═══
    real_mg, pred_mg = [], []
    for t in MG_TEST:
        p = anthro.calculate_pourcentage_mg(t["age"], t["plis"], t["sport"], t["sexe"])
        if p > 0:
            pred_mg.append(p)
            real_mg.append(t["real"])

    if len(real_mg) >= 3:
        all_metrics["mg"] = eval_regression("Body Fat %MG", real_mg, pred_mg, "%MG")
        eval_bland_altman("Body Fat %MG", real_mg, pred_mg, "%MG")
        # Classification version
        true_cat = [mg_to_cat(v) for v in real_mg]
        pred_cat = [mg_to_cat(v) for v in pred_mg]
        eval_classification("Body Fat Category", true_cat, pred_cat, ["Faible", "Optimal", "Élevé"])

    # ═══ 2. VMA ═══
    real_vma, pred_vma = [], []
    for t in VMA_TEST:
        p = perf.calculate_vma(t["distance"], t["poste"], t["niveau"], t["age"], 'football')
        if p > 0:
            pred_vma.append(p)
            real_vma.append(t["real"])

    if len(real_vma) >= 3:
        all_metrics["vma"] = eval_regression("VMA", real_vma, pred_vma, "km/h")
        eval_bland_altman("VMA", real_vma, pred_vma, "km/h")

    # ═══ 3. VO2max ═══
    real_vo2, pred_vo2 = [], []
    for t in VO2_TEST:
        p = perf.calculate_vo2max(t["distance"], t["age"], t["poste"], t["sport"])
        if p > 0:
            pred_vo2.append(p)
            real_vo2.append(t["real"])

    if len(real_vo2) >= 3:
        all_metrics["vo2max"] = eval_regression("VO2max", real_vo2, pred_vo2, "ml/kg/min")
        eval_bland_altman("VO2max", real_vo2, pred_vo2, "ml/kg/min")

    # ═══ 4. Recommender ═══
    true_prio, pred_prio = [], []
    for t in REC_TEST:
        expected = t.pop("expected")
        sport = t.get("sport", "football")
        recs = recommender.generate_recommendations(t, sport)
        pred_label = priority_label(recs) if recs else "Basse"
        true_prio.append(expected)
        pred_prio.append(pred_label)
        t["expected"] = expected

    eval_classification("Recommender Priority", true_prio, pred_prio, ["Haute", "Moyenne", "Basse"])

    # ═══ 5. Summary Dashboard ═══
    fig, axes = plt.subplots(1, 3, figsize=(15, 5))
    fig.suptitle('Model Performance Summary', color='white', fontsize=14, fontweight='bold')
    fig.patch.set_facecolor('#1a1a2e')

    names = []
    r2_vals = []
    mae_vals = []
    mape_vals = []
    for key, label in [("mg", "%MG"), ("vma", "VMA"), ("vo2max", "VO2max")]:
        if key in all_metrics:
            names.append(label)
            r2_vals.append(all_metrics[key]["r2"])
            mae_vals.append(all_metrics[key]["mae"])
            mape_vals.append(all_metrics[key]["mape"])

    if names:
        ax = axes[0]
        dark_ax(ax, 'R² Score')
        bars = ax.bar(names, r2_vals, color=COLORS[:len(names)], edgecolor='white', linewidth=0.5, zorder=3)
        ax.set_ylim(0, 1.1)
        ax.axhline(y=0.8, color='#00b4d8', linestyle='--', alpha=0.5, label='Good (0.8)')
        for b, v in zip(bars, r2_vals):
            ax.text(b.get_x()+b.get_width()/2, b.get_height()+0.02, f'{v:.3f}', ha='center', color='white', fontsize=9)
        ax.legend(facecolor='#16213e', edgecolor='#533483', labelcolor='white', fontsize=8)

        ax = axes[1]
        dark_ax(ax, 'MAE')
        bars = ax.bar(names, mae_vals, color=COLORS[:len(names)], edgecolor='white', linewidth=0.5, zorder=3)
        for b, v in zip(bars, mae_vals):
            ax.text(b.get_x()+b.get_width()/2, b.get_height()+0.05, f'{v:.2f}', ha='center', color='white', fontsize=9)

        ax = axes[2]
        dark_ax(ax, 'MAPE %')
        bars = ax.bar(names, mape_vals, color=COLORS[:len(names)], edgecolor='white', linewidth=0.5, zorder=3)
        ax.axhline(y=10, color='#00b4d8', linestyle='--', alpha=0.5, label='Good (<10%)')
        for b, v in zip(bars, mape_vals):
            ax.text(b.get_x()+b.get_width()/2, b.get_height()+0.3, f'{v:.1f}%', ha='center', color='white', fontsize=9)
        ax.legend(facecolor='#16213e', edgecolor='#533483', labelcolor='white', fontsize=8)

    plt.tight_layout()
    path = os.path.join(OUT, "summary_dashboard.png")
    plt.savefig(path, bbox_inches='tight')
    plt.close()
    print(f"\n  Summary saved: {path}")

    # ═══ Save full text report ═══
    report_path = os.path.join(OUT, "full_report.txt")
    with open(report_path, 'w', encoding='utf-8') as f:
        f.write("MODEL PERFORMANCE EVALUATION REPORT\n")
        f.write("="*50 + "\n\n")
        for key, label in [("mg", "Body Fat %MG"), ("vma", "VMA"), ("vo2max", "VO2max")]:
            if key in all_metrics:
                m = all_metrics[key]
                f.write(f"{label}:\n")
                f.write(f"  MAE  = {m['mae']:.3f}\n")
                f.write(f"  RMSE = {m['rmse']:.3f}\n")
                f.write(f"  R²   = {m['r2']:.4f}\n")
                f.write(f"  MAPE = {m['mape']:.1f}%\n\n")

    print(f"\n{'█'*60}")
    print(f"  ALL RESULTS SAVED TO: {OUT}")
    print(f"{'█'*60}\n")


if __name__ == '__main__':
    main()

import { apiFetch } from "./api.js";

let monthlyTotals = {
  totalIncome: 0,
  totalExpense: 0,
  profit: 0,
};

// Betöltjük a mentett monthlyTotals adatokat ha vannak
const savedTotals = localStorage.getItem("monthlyTotals");
if (savedTotals) {
  monthlyTotals = JSON.parse(savedTotals);
}

if (!localStorage.getItem("token")) {
  window.location.href = "login.html";
}

let lineChartInstance = null;
let barChartInstance = null;

document.addEventListener("DOMContentLoaded", () => {
  // Mobile menu toggle for sidebar
  const mobileMenuToggle = document.getElementById("mobileMenuToggle");
  const mobileMenuToggleBtn = document.getElementById("mobileMenuToggleBtn");
  const mobileOverlay = document.getElementById("mobileOverlay");
  const sidebar = document.querySelector(".sidebar");

  // Function to toggle menu
  const toggleMenu = () => {
    if (mobileMenuToggle) mobileMenuToggle.classList.toggle("active");
    if (mobileMenuToggleBtn) mobileMenuToggleBtn.classList.toggle("active");
    if (sidebar) sidebar.classList.toggle("active");
    if (mobileOverlay) mobileOverlay.classList.toggle("active");
  };

  // Function to close menu
  const closeMenu = () => {
    if (mobileMenuToggle) mobileMenuToggle.classList.remove("active");
    if (mobileMenuToggleBtn) mobileMenuToggleBtn.classList.remove("active");
    if (sidebar) sidebar.classList.remove("active");
    if (mobileOverlay) mobileOverlay.classList.remove("active");
  };

  // Add click handler to both buttons
  if (mobileMenuToggle) {
    mobileMenuToggle.addEventListener("click", toggleMenu);
  }
  
  if (mobileMenuToggleBtn) {
    mobileMenuToggleBtn.addEventListener("click", toggleMenu);
  }

  // Close menu when clicking overlay
  if (mobileOverlay) {
    mobileOverlay.addEventListener("click", closeMenu);
  }

  // Close sidebar when clicking a link
  if (sidebar) {
    const menuLinks = sidebar.querySelectorAll("a");
    menuLinks.forEach((link) => {
      link.addEventListener("click", closeMenu);
    });
  }

  // Betöltjük az éves bevételi adatokat
  loadYearlyRevenueData();

  // Betöltjük az AI insights adatokat
  const period = getCurrentPeriod();
  loadAIInsight(period);

  const progressCanvas = document.getElementById("barchart");
  if (progressCanvas) {
    // Kezdetben 0%-kal inicializáljuk
    barChartInstance = new Chart(progressCanvas, {
      type: "bar",
      data: {
        labels: [""],
        datasets: [
          {
            label: "Teljesítés",
            data: [0],
            backgroundColor: "#84bd00",
            borderRadius: 999,
            borderSkipped: false,
            barThickness: 30,
          },
        ],
      },
      options: {
        indexAxis: "y",
        responsive: true,
        maintainAspectRatio: false,
        scales: {
          x: {
            min: 0,
            max: 100,
            display: false,
            grid: { display: false },
          },
          y: {
            display: false,
            grid: { display: false },
          },
        },
        plugins: {
          legend: { display: false },
          tooltip: { enabled: true },
        },
        layout: { padding: 0 },
      },
    });
  }

  const donutCanvas = document.getElementById("myChart");
  if (donutCanvas) {
    // Betöltjük a legnagyobb profit rátájú termékeket
    loadTopProfitRateProducts(donutCanvas);
  }

  const lineCanvas = document.getElementById("lineChart");
  const expenseCanvas = document.getElementById("expenseChart");

  if (lineCanvas || expenseCanvas) {
    // Betöltjük az elérhető éveket és az aktuális évet
    const yearSelect = document.getElementById("year-select");
    if (yearSelect) {
      loadAvailableYears().then(() => {
        // Betöltjük az első/alapértelmezett év adatait
        if (yearSelect.value) {
          loadRevenueData(yearSelect.value);
          loadExpenseData(yearSelect.value);
        }
      });

      // Eseménykezelő az év változásakor
      yearSelect.addEventListener("change", (e) => {
        loadRevenueData(e.target.value);
        loadExpenseData(e.target.value);
      });
    } else {
      // Ha nincs év választó, alapértelmezett adatokkal töltjük be
      const currentYear = new Date().getFullYear();
      loadRevenueData(currentYear);
      loadExpenseData(currentYear);
    }
  }

  // AI insights refresh button
  const refreshAiBtn = document.getElementById("refresh-ai-btn");
  if (refreshAiBtn) {
    refreshAiBtn.addEventListener("click", async () => {
      const period = getCurrentPeriod();

      if (
        monthlyTotals.totalIncome === 0 &&
        monthlyTotals.totalExpense === 0
      ) {
        alert("Nincs még elég adat az AI elemzéshez.");
        return;
      }

      try {
        refreshAiBtn.disabled = true;
        refreshAiBtn.textContent = "⏳ Frissítés...";

        console.log("AI frissítés kérése:", `/api/insights/refresh?period=${period}`);

        const dto = await apiFetch(
          `/api/insights/refresh?period=${period}`,
          {
            method: "POST"
          }
        );

        console.log("AI frissítés válasz:", dto);

        if (!dto || !dto.insightJson) {
          console.error("Hiányzó vagy hibás válasz a szervertől");
          showInsightError();
          return;
        }

        let insight;
        try {
          insight = JSON.parse(dto.insightJson);
          console.log("Parsed insight:", insight);
        } catch (parseError) {
          console.error("JSON parsing hiba a frissítésnél:", parseError);
          console.error("Hibás JSON:", dto.insightJson);
          showInsightError();
          return;
        }

        renderAIInsight(dto, insight);
        console.log("AI elemzés sikeresen frissítve");

      } catch (error) {
        console.error("Hiba az AI frissítés során:", error);
        console.error("Hiba részletei:", error.message);
        showInsightError();
      } finally {
        refreshAiBtn.disabled = false;
        refreshAiBtn.textContent = "Frissítés";
      }
    });
  }
});

async function loadYearlyRevenueData() {
  const currentYear = new Date().getFullYear();

  try {
    // Lekérjük az éves célt
    const goal = await apiFetch(`/api/income-goals/${currentYear}`);
    // Lekérjük az éves összesített bevételt
    const incomeSummary = await apiFetch("/api/incomes/summary/yearly");
    // Lekérjük az éves összesített kiadásokat
    const expenseSummary = await apiFetch("/api/expenses/summary/yearly");

    console.log("Cél adatok:", goal);
    console.log("Bevétel összesítés:", incomeSummary);
    console.log("Kiadás összesítés:", expenseSummary);

    // Kikeressük az aktuális év adatait az összesítésekből
    const incomeSummaryData = Array.isArray(incomeSummary) ? incomeSummary : [];
    const expenseSummaryData = Array.isArray(expenseSummary)
      ? expenseSummary
      : [];

    console.log("Income summary data (összes elem):", incomeSummaryData);
    console.log("Expense summary data (összes elem):", expenseSummaryData);
    console.log("Keresett év:", currentYear);

    const currentYearIncomeData = incomeSummaryData.find(
      (item) => item.year === currentYear,
    );
    const currentYearExpenseData = expenseSummaryData.find(
      (item) => item.year === currentYear,
    );

    console.log("Aktuális év bevétel adat:", currentYearIncomeData);
    console.log("Aktuális év kiadás adat:", currentYearExpenseData);

    // Ha nem találtunk adatot, próbáljuk meg az első elemet használni ha van
    let totalRevenue = 0;
    let totalExpense = 0;

    if (currentYearIncomeData) {
      totalRevenue =
        currentYearIncomeData.totalincome ||
        currentYearIncomeData.total ||
        currentYearIncomeData.totalIncome ||
        currentYearIncomeData.totalAmount ||
        currentYearIncomeData.amount ||
        0;
    } else if (incomeSummaryData.length > 0) {
      console.log(
        "Nem találtuk az aktuális évet, első elem használata:",
        incomeSummaryData[0],
      );
      const firstItem = incomeSummaryData[0];
      totalRevenue =
        firstItem.totalincome ||
        firstItem.total ||
        firstItem.totalIncome ||
        firstItem.totalAmount ||
        firstItem.amount ||
        0;
    }

    if (currentYearExpenseData) {
      totalExpense =
        currentYearExpenseData.totalexpense ||
        currentYearExpenseData.total ||
        currentYearExpenseData.totalExpense ||
        currentYearExpenseData.totalAmount ||
        currentYearExpenseData.amount ||
        0;
    } else if (expenseSummaryData.length > 0) {
      console.log(
        "Nem találtuk az aktuális évet, első elem használata:",
        expenseSummaryData[0],
      );
      const firstItem = expenseSummaryData[0];
      totalExpense =
        firstItem.totalexpense ||
        firstItem.total ||
        firstItem.totalExpense ||
        firstItem.totalAmount ||
        firstItem.amount ||
        0;
    }

    console.log("Kinyert bevétel érték:", totalRevenue);
    console.log("Kinyert kiadás érték:", totalExpense);

    const goalAmount = goal && goal.targetAmount ? goal.targetAmount : 0;

    // Számítjuk a profitot
    const profit = totalRevenue - totalExpense;

    monthlyTotals.totalIncome = totalRevenue;
    monthlyTotals.totalExpense = totalExpense;
    monthlyTotals.profit = profit;
    
    // Mentjük a localStorage-ba
    localStorage.setItem("monthlyTotals", JSON.stringify(monthlyTotals));

    // Számítjuk a teljesítési százalékot
    let percent = 0;
    if (goalAmount > 0) {
      percent = Math.min(100, Math.round((totalRevenue / goalAmount) * 100));
    }

    console.log(
      `Bevétel: ${totalRevenue}, Kiadás: ${totalExpense}, Profit: ${profit}, Cél: ${goalAmount}, Teljesítés: ${percent}%`,
    );

    // Frissítjük a UI-t
    updateRevenueDisplay(
      totalRevenue,
      totalExpense,
      profit,
      goalAmount,
      percent,
    );
  } catch (error) {
    console.error("Hiba az éves adatok betöltése során:", error);
    // Ha hiba van, alapértelmezett értékekkel töltjük ki
    updateRevenueDisplay(0, 0, 0, 0, 0);
  }
}

function updateRevenueDisplay(
  totalRevenue,
  totalExpense,
  profit,
  goalAmount,
  percent,
) {
  // Frissítjük az összes bevétel megjelenítését
  const revenueElement = document.getElementById("revenue-sum");
  if (revenueElement) {
    revenueElement.textContent = `${totalRevenue.toLocaleString("hu-HU")} RON`;
  }

  // Frissítjük az összes kiadás megjelenítését
  const expenseElement = document.getElementById("expense-sum");
  if (expenseElement) {
    expenseElement.textContent = `${totalExpense.toLocaleString("hu-HU")} RON`;
  }

  // Frissítjük a profit megjelenítését
  const profitElement = document.getElementById("profit-sum");
  if (profitElement) {
    const profitClass = profit >= 0 ? "text-success" : "text-danger";
    profitElement.className = `cardsum ${profitClass}`;
    profitElement.textContent = `${profit.toLocaleString("hu-HU")} RON`;
  }

  // Számítjuk és frissítjük a profitrátát
  let profitRate = 0;
  let profitRateColor = "text-muted";
  let profitRateLabel = "Nincs adat";

  if (totalRevenue > 0) {
    profitRate = (profit / totalRevenue) * 100;

    // Kategóriák és színek meghatározása
    if (profitRate < 0) {
      profitRateColor = "text-danger";
      profitRateLabel = "Veszteséges";
    } else if (profitRate < 15) {
      profitRateColor = "text-warning";
      profitRateLabel = "Alacsony";
    } else if (profitRate < 30) {
      profitRateColor = "text-info";
      profitRateLabel = "Átlagos";
    } else {
      profitRateColor = "text-success";
      profitRateLabel = "Kiváló";
    }
  }

  const profitRateElement = document.getElementById("profit-rate");
  if (profitRateElement) {
    profitRateElement.className = `cardsum ${profitRateColor}`;
    profitRateElement.textContent = `${profitRate.toFixed(1)}%`;
  }

  const profitRateLabelElement = document.getElementById("profit-rate-label");
  if (profitRateLabelElement) {
    profitRateLabelElement.textContent = profitRateLabel;
  }

  const profitRateDescElement = document.getElementById("profit-rate-desc");
  if (profitRateDescElement) {
    profitRateDescElement.textContent =
      "A bevétel hány százaléka marad meg nyereségként a költségek levonása után";
  }

  // Frissítjük a célösszeget
  const progressNote = document.querySelector(".progress-note");
  if (progressNote && goalAmount > 0) {
    progressNote.textContent = `${goalAmount.toLocaleString("hu-HU")} RON kitűzött limit – jelenleg ${percent}% teljesítve.`;
  } else if (progressNote) {
    progressNote.textContent = "Nincs megadva éves bevételi cél.";
  }

  // Frissítjük a bar chart-ot
  if (barChartInstance) {
    barChartInstance.data.datasets[0].data = [percent];
    barChartInstance.update();
  }
}

async function loadAIInsight(period) {
  try {
    console.log("AI insight lekérése:", `/api/insights?period=${period}`);
    const dto = await apiFetch(`/api/insights?period=${period}`);
    
    console.log("AI hívás válasz (teljes DTO):", dto);
    console.log("AI hívás válasz típusa:", typeof dto);
    console.log("AI hívás válasz insightJson:", dto?.insightJson);

    if (!dto) {
      console.warn("Nincs AI insight DTO válasz");
      showNoInsightState();
      return;
    }

    if (!dto.insightJson) {
      console.warn("Nincs insightJson mező a válaszban");
      showNoInsightState();
      return;
    }

    let insight;
    try {
      insight = JSON.parse(dto.insightJson);
      console.log("Parsed insight objektum:", insight);
    } catch (parseError) {
      console.error("JSON parsing hiba:", parseError);
      console.error("Hibás JSON:", dto.insightJson);
      showInsightError();
      return;
    }

    renderAIInsight(dto, insight);
  } catch (error) {
    console.error("AI insight betöltési hiba:", error);
    console.error("Hiba részletei:", error.message, error.stack);
    showInsightError();
  }
}

function getCurrentPeriod() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`;
}

function renderAIInsight(dto, insights) {
  // Validáljuk az insights objektumot
  if (!insights) {
    console.error("Insights objektum hiányzik");
    showInsightError();
    return;
  }

  // Risk badge
  const riskBadge = document.getElementById("ai-risk-badge");
  if (riskBadge) {
    const map = {
      low: ["badge-success", "Alacsony kockázat"],
      medium: ["badge-warning", "Közepes kockázat"],
      high: ["badge-danger", "Magas kockázat"],
    };
    const [cls, txt] = map[insights.riskLevel] ?? [
      "badge-secondary",
      "Ismeretlen",
    ];
    riskBadge.innerHTML = `<span class="badge ${cls}">${txt}</span>`;
  }

  // Main issue
  const mainIssue = document.getElementById("ai-main-issue");
  if (mainIssue) mainIssue.textContent = insights.mainIssue || "Nincs megadva";

  // Insights list
  const insightsContainer = document.getElementById("ai-insights");
  if (insightsContainer && Array.isArray(insights.insights) && insights.insights.length > 0) {
    insightsContainer.replaceChildren(...insights.insights.map((text) => {
      const paragraph = document.createElement("p");
      paragraph.className = "mb-1";
      paragraph.textContent = `• ${text}`;
      return paragraph;
    }));
  } else if (insightsContainer) {
    insightsContainer.innerHTML = '<p class="mb-0 text-muted small">Nincs elérhető betekintés.</p>';
  }

  // Forecast
  const forecastPercentage = document.getElementById("forecast-percentage");
  const forecastDescription = document.getElementById("forecast-description");
  if (forecastPercentage)
    forecastPercentage.textContent = normalizePercentText(insights.trendInterval) || "N/A";
  if (forecastDescription)
    forecastDescription.textContent = insights.trendForecast || "Nincs előrejelzés";

  if (forecastDescription)
    forecastDescription.textContent = normalizePercentText(forecastDescription.textContent);

  // Recommendations
  const recommendationsContainer =
    document.getElementById("ai-recommendations");
  if (recommendationsContainer && Array.isArray(insights.recommendations) && insights.recommendations.length > 0) {
    recommendationsContainer.replaceChildren(...insights.recommendations.map((r) => {
      const item = document.createElement("div");
      item.className = "mb-2";
      const action = document.createElement("strong");
      action.textContent = r.action || "Nincs művelet";
      const target = document.createElement("div");
      target.className = "text-muted small";
      target.textContent = r.target || "Nincs célpont";
      const impact = document.createElement("div");
      impact.className = "text-muted small";
      impact.textContent = r.expectedImpact || "Nincs várható hatás";
      item.append(action, target, impact);
      return item;
    }));
  } else if (recommendationsContainer) {
    recommendationsContainer.innerHTML = '<p class="text-muted small">Nincsenek ajánlások.</p>';
  }
}

function normalizePercentText(value) {
  return value ? String(value).replace(/%+/g, "%") : "";
}

function showNoInsightState() {
  const riskBadge = document.getElementById("ai-risk-badge");
  if (riskBadge) {
    riskBadge.innerHTML =
      '<span class="badge badge-secondary">Nincs adat</span>';
  }

  const mainIssue = document.getElementById("ai-main-issue");
  if (mainIssue) {
    mainIssue.textContent = "Nincs elérhető AI elemzés erre az időszakra";
  }

  const insightsContainer = document.getElementById("ai-insights");
  if (insightsContainer) {
    insightsContainer.innerHTML =
      '<p class="mb-0 text-muted small">Nincs megjeleníthető adat.</p>';
  }

  const forecastPercentage = document.getElementById("forecast-percentage");
  const forecastDescription = document.getElementById("forecast-description");
  if (forecastPercentage) forecastPercentage.textContent = "N/A";
  if (forecastDescription)
    forecastDescription.textContent = "Nincs előrejelzés";

  const recommendationsContainer =
    document.getElementById("ai-recommendations");
  if (recommendationsContainer) {
    recommendationsContainer.innerHTML =
      '<p class="text-muted small">Nincsenek ajánlások.</p>';
  }
}

function showInsightError() {
  const riskBadge = document.getElementById("ai-risk-badge");
  if (riskBadge) {
    riskBadge.innerHTML = '<span class="badge badge-danger">Hiba</span>';
  }

  const mainIssue = document.getElementById("ai-main-issue");
  if (mainIssue) {
    mainIssue.textContent = "Hiba történt az AI elemzés betöltése során";
  }

  const insightsContainer = document.getElementById("ai-insights");
  if (insightsContainer) {
    insightsContainer.innerHTML =
      '<p class="mb-0 text-danger small">Az adatok betöltése sikertelen.</p>';
  }

  const forecastPercentage = document.getElementById("forecast-percentage");
  const forecastDescription = document.getElementById("forecast-description");
  if (forecastPercentage) forecastPercentage.textContent = "Hiba";
  if (forecastDescription)
    forecastDescription.textContent = "Nem sikerült betölteni az előrejelzést";

  const recommendationsContainer =
    document.getElementById("ai-recommendations");
  if (recommendationsContainer) {
    recommendationsContainer.innerHTML =
      '<p class="text-danger small">Az ajánlások betöltése sikertelen. Kérjük, próbálja újra később.</p>';
  }
}

async function loadAvailableYears() {
  const yearSelect = document.getElementById("year-select");
  if (!yearSelect) return;

  try {
    // Lekérjük az összesítő végpontot
    const summary = await apiFetch("/api/incomes/summary");
    console.log("Summary API válasz:", summary);

    const summaryData = Array.isArray(summary)
      ? summary
      : summary.data || summary.content || [];
    console.log("Feldolgozott summary adatok:", summaryData);

    // Egyedi évek kiszűrése
    const years = [
      ...new Set(summaryData.map((item) => item.year).filter((y) => y)),
    ];
    years.sort((a, b) => b - a);

    // Ha nincsenek adatok, alapértelmezett évek
    if (years.length === 0) {
      console.warn(
        "Nem találtunk éveket az adatbázisban, alapértelmezett évek használata",
      );
      years.push(new Date().getFullYear(), new Date().getFullYear() - 1);
    }

    console.log("Elérhető évek:", years);

    // Select feltöltése
    yearSelect.innerHTML = "";
    years.forEach((year, index) => {
      const option = document.createElement("option");
      option.value = year;
      option.textContent = year;
      if (index === 0) option.selected = true; // Az első év legyen kiválasztva
      yearSelect.appendChild(option);
    });
  } catch (error) {
    console.error("Hiba az évek betöltése során:", error);
    // Fallback: alapértelmezett évek
    const currentYear = new Date().getFullYear();
    yearSelect.innerHTML = `
      <option value="${currentYear}" selected>${currentYear}</option>
      <option value="${currentYear - 1}">${currentYear - 1}</option>
    `;
  }
}

async function loadRevenueData(year) {
  const lineCanvas = document.getElementById("lineChart");
  if (!lineCanvas) return;

  try {
    // API hívások az adott év adataiért (ugyanaz mint a reports.js-ben)
    const incomes = await apiFetch(`/api/incomes?year=${year}`);

    const incomesData = Array.isArray(incomes) ? incomes : [];

    const monthNames = {
      1: "Január",
      2: "Február",
      3: "Március",
      4: "Április",
      5: "Május",
      6: "Június",
      7: "Július",
      8: "Augusztus",
      9: "Szeptember",
      10: "Október",
      11: "November",
      12: "December",
    };

    // Hónapok szerint csoportosítás
    const monthlyData = new Map();

    incomesData.forEach((i) => {
      const key = i.month;
      const existing = monthlyData.get(key) || 0;
      monthlyData.set(key, existing + i.amount);
    });

    // Rendezés és formázás a Chart.js számára
    const sortedMonths = [...monthlyData.keys()].sort((a, b) => a - b);
    const labels = sortedMonths.map((month) => monthNames[month]);
    const values = sortedMonths.map((month) => monthlyData.get(month));

    // Ha már létezik a grafikon, töröljük
    if (lineChartInstance) {
      lineChartInstance.destroy();
    }

    const ctx = lineCanvas.getContext("2d");
    lineChartInstance = new Chart(ctx, {
      type: "line",
      data: {
        labels: labels,
        datasets: [
          {
            label: "Bevétel (RON)",
            data: values,
            borderColor: "#1e3d17",
            backgroundColor: "rgba(241, 243, 224, 0.7)",
            tension: 0.4,
            pointBackgroundColor: "#F1F3E0",
            pointRadius: 6,
            fill: true,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        layout: { padding: 20 },
        scales: {
          x: {
            ticks: { color: "#1e3d17" },
            grid: { color: "#DBE6CB" },
          },
          y: {
            ticks: {
              color: "#1e3d17",
              maxTicksLimit: 8,
            },
            grid: { color: "rgba(0, 0, 0, 0.13)" },
          },
        },
        plugins: {
          legend: {
            display: true,
            labels: { color: "#1e3d17" },
          },
          tooltip: {
            mode: "index",
            intersect: false,
          },
        },
      },
    });
  } catch (error) {
    console.error("Hiba a bevételi adatok betöltése során:", error);
    // Fallback: statikus adatok megjelenítése hiba esetén
    if (lineChartInstance) {
      lineChartInstance.destroy();
    }
    const ctx = lineCanvas.getContext("2d");
    lineChartInstance = new Chart(ctx, {
      type: "line",
      data: {
        labels: [
          "2025-10-14",
          "2025-10-15",
          "2025-10-16",
          "2025-10-17",
          "2025-10-18",
          "2025-10-19",
          "2025-10-20",
        ],
        datasets: [
          {
            label: "Bevétel (RON)",
            data: [1200, 800, 1000, 1400, 1100, 900, 1500],
            borderColor: "#1e3d17",
            backgroundColor: "rgba(241, 243, 224, 0.7)",
            tension: 0.4,
            pointBackgroundColor: "#F1F3E0",
            pointRadius: 6,
            fill: true,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        layout: { padding: 20 },
        scales: {
          x: {
            ticks: { color: "#F1F3E0" },
            grid: { color: "#DBE6CB" },
          },
          y: {
            ticks: {
              color: "#1e3d17",
              maxTicksLimit: 8,
            },
            grid: { color: "rgba(0, 0, 0, 0.13)" },
          },
        },
        plugins: {
          legend: {
            display: true,
            labels: { color: "#1e3d17" },
          },
          tooltip: {
            mode: "index",
            intersect: false,
          },
        },
      },
    });
  }
}

async function loadTopProfitRateProducts(canvas) {
  try {
    // Lekérjük az összes terméket
    const response = await apiFetch("/api/products");
    const products = Array.isArray(response)
      ? response
      : (response.data ?? response.content ?? []);

    // Kiszámítjuk minden termék profit rátáját és szűrjük azokat, amiknek van ára
    const productsWithProfitRate = products
      .filter((product) => product.avgPrice && product.avgPrice > 0)
      .map((product) => {
        const profit = (product.avgPrice || 0) - (product.avgCost || 0);
        const profitRate = (profit / product.avgPrice) * 100;
        return {
          name: product.name,
          profitRate: profitRate,
          profit: profit,
        };
      });

    // Rendezzük profit ráta szerint csökkenő sorrendbe és vegyük a top 5-öt
    const topProducts = productsWithProfitRate
      .sort((a, b) => b.profitRate - a.profitRate)
      .slice(0, 5);

    // Színek a charthoz
    const colors = ["#b91d47", "#00aba9", "#c5d379", "#e8c3b9", "#f7b731"];

    // Létrehozzuk a chartot
    new Chart(canvas, {
      type: "doughnut",
      data: {
        labels: topProducts.map((p) => p.name),
        datasets: [
          {
            backgroundColor: colors.slice(0, topProducts.length),
            data: topProducts.map((p) => p.profitRate.toFixed(2)),
          },
        ],
      },
      options: {
        plugins: {
          legend: { display: false },
          title: { display: false },
          tooltip: {
            enabled: true,
            callbacks: {
              label: function (context) {
                const label = context.label || "";
                const value = context.parsed || 0;
                return `${label}: ${value}% profit ráta`;
              },
            },
          },
        },
      },
    });
  } catch (error) {
    console.error("Hiba a profit ráta adatok betöltésekor:", error);
    // Hiba esetén alapértelmezett üres chartot hozunk létre
    new Chart(canvas, {
      type: "doughnut",
      data: {
        labels: ["Nincs adat"],
        datasets: [
          {
            backgroundColor: ["#cccccc"],
            data: [100],
          },
        ],
      },
      options: {
        plugins: {
          legend: { display: false },
          title: { display: false },
          tooltip: { enabled: false },
        },
      },
    });
  }
}
let expenseChartInstance = null;

function buildMonthlySummary() {
  return {
    totalIncome: monthlyTotals.totalIncome,
    totalExpense: monthlyTotals.totalExpense,
    profit: monthlyTotals.profit,
  };
}

async function loadExpenseData(year) {
  const expenseCanvas = document.getElementById("expenseChart");
  if (!expenseCanvas) return;

  try {
    // API hívás az adott év kiadásaiért
    const expenses = await apiFetch(`/api/expenses?year=${year}`);

    const expensesData = Array.isArray(expenses) ? expenses : [];

    const monthNames = {
      1: "Január",
      2: "Február",
      3: "Március",
      4: "Április",
      5: "Május",
      6: "Június",
      7: "Július",
      8: "Augusztus",
      9: "Szeptember",
      10: "Október",
      11: "November",
      12: "December",
    };

    // Hónapok szerint csoportosítás
    const monthlyData = new Map();

    expensesData.forEach((e) => {
      const key = e.month;
      const existing = monthlyData.get(key) || 0;
      monthlyData.set(key, existing + e.amount);
    });

    // Rendezés és formázás a Chart.js számára
    const sortedMonths = [...monthlyData.keys()].sort((a, b) => a - b);
    const labels = sortedMonths.map((month) => monthNames[month]);
    const values = sortedMonths.map((month) => monthlyData.get(month));

    // Ha már létezik a grafikon, töröljük
    if (expenseChartInstance) {
      expenseChartInstance.destroy();
    }

    const ctx = expenseCanvas.getContext("2d");
    expenseChartInstance = new Chart(ctx, {
      type: "line",
      data: {
        labels: labels,
        datasets: [
          {
            label: "Kiadás (RON)",
            data: values,
            borderColor: "#9f2f3f",
            backgroundColor: "rgba(159, 47, 63, 0.16)",
            tension: 0.4,
            pointBackgroundColor: "#fff1f3",
            pointBorderColor: "#9f2f3f",
            pointRadius: 6,
            fill: true,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        layout: { padding: 0.1 },
        scales: {
          x: {
            ticks: { color: "#1e3d17" },
            grid: { color: "#DBE6CB" },
          },
          y: {
            beginAtZero: false,
            ticks: {
              color: "#1e3d17",
              maxTicksLimit: 8,
            },
            grid: { color: "rgba(0, 0, 0, 0.13)" },
          },
        },
        plugins: {
          legend: {
            display: true,
            labels: { color: "#1e3d17" },
          },
          tooltip: {
            mode: "index",
            intersect: false,
          },
        },
      },
    });
  } catch (error) {
    console.error("Hiba a kiadási adatok betöltése során:", error);
    // Fallback: statikus adatok megjelenítése hiba esetén
    if (expenseChartInstance) {
      expenseChartInstance.destroy();
    }
    const ctx = expenseCanvas.getContext("2d");
    expenseChartInstance = new Chart(ctx, {
      type: "line",
      data: {
        labels: [
          "2025-10-14",
          "2025-10-15",
          "2025-10-16",
          "2025-10-17",
          "2025-10-18",
          "2025-10-19",
          "2025-10-20",
        ],
        datasets: [
          {
            label: "Kiadás (RON)",
            data: [800, 600, 700, 900, 750, 650, 1000],
            borderColor: "#9f2f3f",
            backgroundColor: "rgba(159, 47, 63, 0.16)",
            tension: 0.4,
            pointBackgroundColor: "#fff1f3",
            pointBorderColor: "#9f2f3f",
            pointRadius: 6,
            fill: true,
          },
        ],
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        layout: { padding: 20 },
        scales: {
          x: {
            ticks: { color: "#394955" },
            grid: { color: "#DBE6CB" },
          },
          y: {
            beginAtZero: true,
            ticks: {
              color: "#1e3d17",
              maxTicksLimit: 8,
            },
            grid: { color: "rgba(0, 0, 0, 0.13)" },
          },
        },
        plugins: {
          legend: {
            display: true,
            labels: { color: "#1e3d17" },
          },
          tooltip: {
            mode: "index",
            intersect: false,
          },
        },
      },
    });
  }
}

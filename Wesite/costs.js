import { apiFetch } from "./api.js";

const API_BASE_URL = window.APP_CONFIG.apiBaseUrl;

/* =========================
   MOBILE MENU
========================= */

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
});

/* =========================
   SEGÉDFÜGGVÉNYEK
========================= */

function resetRevenueForm() {
  document.getElementById("revenue-year").value = "";
  document.getElementById("revenue-month").value = "";
  document.getElementById("revenue-amount").value = "";
}

function resetExpenseForm() {
  document.getElementById("expense-year").value = "";
  document.getElementById("expense-month").value = "";
  document.getElementById("expense-amount").value = "";
}

function reloadReportIfVisible() {
  const reportContainer = document.getElementById("report-container");
  if (reportContainer && reportContainer.style.display !== "none") {
    const reportYear = Number(document.getElementById("report-year").value);
    if (reportYear) {
      document.getElementById("load-report").click();
    }
  }
}

/* =========================
   BEVÉTEL RÖGZÍTÉS
========================= */

document.getElementById("save-income").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Mentés...";
  button.disabled = true;

  try {
    const year = Number(document.getElementById("revenue-year").value);
    const month = Number(document.getElementById("revenue-month").value);
    const amount = Number(document.getElementById("revenue-amount").value);

    if (!year || !month) throw new Error("Add meg az évet és a hónapot!");
    if (isNaN(amount)) throw new Error("Add meg az összeget!");
    if (month < 1 || month > 12) throw new Error("A hónap 1–12 között lehet!");
    if (year < 2000) throw new Error("Az év nem lehet 2000-nél kisebb!");

    await apiFetch("/api/incomes/monthly", {
      method: "POST",
      body: JSON.stringify({ year, month, amount })
    });

    alert("Bevétel sikeresen rögzítve!");
    resetRevenueForm();
    reloadReportIfVisible();

  } catch (e) {
    alert(e.message || "Hiba a bevétel mentése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

document.getElementById("reset-revenue").addEventListener("click", () => {
  resetRevenueForm();
});

/* =========================
   KIADÁS RÖGZÍTÉS
========================= */

document.getElementById("save-expense").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Mentés...";
  button.disabled = true;

  try {
    const year = Number(document.getElementById("expense-year").value);
    const month = Number(document.getElementById("expense-month").value);
    const amount = Number(document.getElementById("expense-amount").value);

    if (!year || !month) throw new Error("Add meg az évet és a hónapot!");
    if (isNaN(amount)) throw new Error("Add meg az összeget!");
    if (month < 1 || month > 12) throw new Error("A hónap 1–12 között lehet!");
    if (year < 2000) throw new Error("Az év nem lehet 2000-nél kisebb!");

    await apiFetch("/api/expenses/monthly", {
      method: "POST",
      body: JSON.stringify({ year, month, amount })
    });

    alert("Kiadás sikeresen rögzítve!");
    resetExpenseForm();
    reloadReportIfVisible();

  } catch (e) {
    alert(e.message || "Hiba a kiadás mentése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

document.getElementById("reset-expense").addEventListener("click", () => {
  resetExpenseForm();
});

/* =========================
   CSV UPLOAD – BEVÉTELEK
========================= */

document.getElementById("upload-revenue-csv").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  const fileInput = document.getElementById("revenue-csv-file");
  const file = fileInput.files[0];

  if (!file) {
    alert("Válassz ki egy CSV fájlt!");
    return;
  }

  button.textContent = "Feltöltés...";
  button.disabled = true;

  try {
    const formData = new FormData();
    formData.append("file", file);

    await apiFetch("/api/incomes/upload", {
      method: "POST",
      body: formData
    });

    alert("Bevételek CSV sikeresen feltöltve!");
    fileInput.value = "";
    reloadReportIfVisible();

  } catch (e) {
    alert(e.message || "Hiba a CSV feltöltése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

/* =========================
   CSV UPLOAD – KIADÁSOK
========================= */

document.getElementById("upload-expense-csv").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  const fileInput = document.getElementById("expense-csv-file");
  const file = fileInput.files[0];

  if (!file) {
    alert("Válassz ki egy CSV fájlt!");
    return;
  }

  button.textContent = "Feltöltés...";
  button.disabled = true;

  try {
    const formData = new FormData();
    formData.append("file", file);

    await apiFetch("/api/expenses/upload", {
      method: "POST",
      body: formData
    });

    alert("Kiadások CSV sikeresen feltöltve!");
    fileInput.value = "";
    reloadReportIfVisible();

  } catch (e) {
    alert(e.message || "Hiba a CSV feltöltése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

/* =========================
   RIPORT BETÖLTÉS
========================= */

document.getElementById("load-report").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Betöltés...";
  button.disabled = true;

  try {
    const yearSelect = document.getElementById("report-year");
    const year = Number(yearSelect.value);
    if (!year) throw new Error("Válassz ki egy évet!");
    if (year < 2001) throw new Error("Az év nem lehet 2001-nél kisebb!");

    const incomes = await apiFetch(`/api/incomes?year=${year}`);
    const expenses = await apiFetch(`/api/expenses?year=${year}`);

    displayReport(incomes ?? [], expenses ?? [], year);

  } catch (e) {
    alert(e.message || "Hiba a riport betöltése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

document.getElementById("clear-report").addEventListener("click", () => {
  const yearSelect = document.getElementById("report-year");
  if (yearSelect && yearSelect.options.length > 0) {
    yearSelect.selectedIndex = 0;
  }
  document.getElementById("report-container").style.display = "none";
  document.getElementById("report-table-body").innerHTML = "";
  document.getElementById("report-table-footer").innerHTML = "";
});

/* =========================
   RIPORT MEGJELENÍTÉS
========================= */

function displayReport(incomes, expenses, year) {
  const incomesData = Array.isArray(incomes) ? incomes : [];
  const expensesData = Array.isArray(expenses) ? expenses : [];

  const monthNames = {
    1: "Január", 2: "Február", 3: "Március", 4: "Április",
    5: "Május", 6: "Június", 7: "Július", 8: "Augusztus",
    9: "Szeptember", 10: "Október", 11: "November", 12: "December"
  };

  const dataMap = new Map();

  incomesData.forEach(i => {
    const key = `${i.year}-${i.month}`;
    dataMap.set(key, { year: i.year, month: i.month, income: i.amount, expense: 0 });
  });

  expensesData.forEach(e => {
    const key = `${e.year}-${e.month}`;
    const row = dataMap.get(key) ?? { year: e.year, month: e.month, income: 0, expense: 0 };
    row.expense = e.amount;
    dataMap.set(key, row);
  });

  const tbody = document.getElementById("report-table-body");
  tbody.innerHTML = "";

  let totalIncome = 0;
  let totalExpense = 0;

  [...dataMap.values()]
    .sort((a, b) => a.month - b.month)
    .forEach(d => {
      const profit = d.income - d.expense;
      totalIncome += d.income;
      totalExpense += d.expense;

      tbody.innerHTML += `
        <tr>
          <td>${d.year}</td>
          <td>${monthNames[d.month]}</td>
          <td class="text-right">${d.income.toLocaleString()}</td>
          <td class="text-right">${d.expense.toLocaleString()}</td>
          <td class="text-right ${profit >= 0 ? "text-success" : "text-danger"}">
            ${profit.toLocaleString()}
          </td>
        </tr>`;
    });

  document.getElementById("report-table-footer").innerHTML = `
    <tr class="bg-light">
      <td colspan="2">Összesen</td>
      <td class="text-right">${totalIncome.toLocaleString()}</td>
      <td class="text-right">${totalExpense.toLocaleString()}</td>
      <td class="text-right ${(totalIncome - totalExpense) >= 0 ? "text-success" : "text-danger"}">
        ${(totalIncome - totalExpense).toLocaleString()}
      </td>
    </tr>
  `;

  document.getElementById("report-container").style.display = "block";
}
/* =========================
   ÉVES BEVÉTELI CÉL
========================= */

// Aktuális év betöltése és évek betöltése az oldal betöltésekor
document.addEventListener("DOMContentLoaded", () => {
  const currentYear = new Date().getFullYear();
  const goalYearInput = document.getElementById("goal-year");
  if (goalYearInput) {
    goalYearInput.value = currentYear;
  }
  
  // Betöltjük az elérhető éveket a riport select-hez
  loadAvailableYears();
});

async function loadAvailableYears() {
  const yearSelect = document.getElementById("report-year");
  if (!yearSelect) return;

  try {
    const token = localStorage.getItem("token");
    if (!token) {
      console.warn("Nincs token, alapértelmezett évek használata");
      setDefaultYears(yearSelect);
      return;
    }

    // Lekérjük az összestő végpontot
    const response = await fetch(`${API_BASE_URL}/api/incomes/summary`, {
      headers: {
        "Authorization": `Bearer ${token}`
      }
    });

    if (!response.ok) {
      throw new Error(`API hiba: ${response.status}`);
    }

    const summary = await response.json();
    const summaryData = Array.isArray(summary) ? summary : summary.data || summary.content || [];
    
    // Egyedi évek kiszűrése
    const years = [...new Set(summaryData.map(item => item.year).filter(y => y))];
    years.sort((a, b) => b - a);

    // Ha nincsenek adatok, alapértelmezett évek
    if (years.length === 0) {
      console.warn("Nem találtunk éveket az adatbázisban, alapértelmezett évek használata");
      setDefaultYears(yearSelect);
      return;
    }

    // Select feltöltése
    yearSelect.innerHTML = '';
    years.forEach((year, index) => {
      const option = document.createElement("option");
      option.value = year;
      option.textContent = year;
      if (index === 0) option.selected = true;
      yearSelect.appendChild(option);
    });

  } catch (error) {
    console.error("Hiba az évek betöltése során:", error);
    setDefaultYears(yearSelect);
  }
}

function setDefaultYears(yearSelect) {
  const currentYear = new Date().getFullYear();
  yearSelect.innerHTML = '';
  for (let i = 0; i < 3; i++) {
    const option = document.createElement("option");
    const year = currentYear - i;
    option.value = year;
    option.textContent = year;
    if (i === 0) option.selected = true;
    yearSelect.appendChild(option);
  }
}

function resetGoalForm() {
  const currentYear = new Date().getFullYear();
  document.getElementById("goal-year").value = currentYear;
  document.getElementById("goal-amount").value = "";
}

document.getElementById("save-goal").addEventListener("click", async (event) => {
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Mentés...";
  button.disabled = true;

  try {
    const year = Number(document.getElementById("goal-year").value);
    const targetAmount = Number(document.getElementById("goal-amount").value);

    if (!year) throw new Error("Az év hiányzik!");
    if (isNaN(targetAmount) || targetAmount <= 0) throw new Error("Add meg a célösszeget!");
    if (year < 2001) throw new Error("Az év nem lehet 2001-nél kisebb!");

    await apiFetch("/api/income-goals", {
      method: "POST",
      body: JSON.stringify({ year, targetAmount })
    });

    alert("Éves bevételi cél sikeresen mentve!");
    document.getElementById("goal-amount").value = "";

  } catch (e) {
    alert(e.message || "Hiba a cél mentése során.");
  } finally {
    button.disabled = false;
    button.textContent = originalText;
  }
});

document.getElementById("reset-goal").addEventListener("click", () => {
  resetGoalForm();
});
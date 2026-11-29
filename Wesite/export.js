const API_BASE_URL = window.APP_CONFIG.apiBaseUrl;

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

  // Betöltjük az elérhető éveket
  loadAvailableYears();

  const exportBtn = document.getElementById("export-btn");
  if (exportBtn) {
    exportBtn.addEventListener("click", handleExport);
  }

  const exportProductsBtn = document.getElementById("export-products-btn");
  if (exportProductsBtn) {
    exportProductsBtn.addEventListener("click", handleProductsExport);
  }
});

async function loadAvailableYears() {
  const yearSelect = document.getElementById("year-select");
  if (!yearSelect) return;

  try {
    const token = localStorage.getItem("token");
    if (!token) {
      console.warn("Nincs token, alaprtelmezett vek hasznlata");
      setDefaultYears(yearSelect);
      return;
    }

    // Lekrjk az sszest vgpontot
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
    
    // Egyedi vek kiszrse
    const years = [...new Set(summaryData.map(item => item.year).filter(y => y))];
    years.sort((a, b) => b - a);

    // Ha nincsenek adatok, alaprtelmezett vek
    if (years.length === 0) {
      console.warn("Nem talltunk veket az adatbzisban, alaprtelmezett vek hasznlata");
      setDefaultYears(yearSelect);
      return;
    }

    // Select feltltse
    yearSelect.innerHTML = '';
    years.forEach((year, index) => {
      const option = document.createElement("option");
      option.value = year;
      option.textContent = year;
      if (index === 0) option.selected = true;
      yearSelect.appendChild(option);
    });

  } catch (error) {
    console.error("Hiba az vek betltse sorn:", error);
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

async function handleExport(event) {
  event.preventDefault();
  
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Exportálás...";
  button.disabled = true;

  try {
    // Összegyűjtjük a form adatokat
    const year = document.getElementById("year-select").value;
    const format = "csv";
    
    const incomesChecked = document.getElementById("dataset-incomes").checked;
    const expensesChecked = document.getElementById("dataset-expenses").checked;

    if (!incomesChecked && !expensesChecked) {
      alert("Kérlek válassz ki legalább egy datasetet!");
      return;
    }

    if (!year) {
      alert("Kérlek válassz ki egy évet!");
      return;
    }

    // Exportáljuk a kiválasztott dataseteket
    if (incomesChecked) {
      await exportData("/api/incomes/export", "bevetelek", year, format);
    }

    if (expensesChecked) {
      await exportData("/api/expenses/export", "kiadasok", year, format);
    }

    alert("Export sikeres!");

  } catch (error) {
    console.error("Export hiba:", error);
    alert(error.message || "Hiba történt az exportálás során.");
  } finally {
    button.textContent = originalText;
    button.disabled = false;
  }
}

async function handleProductsExport(event) {
  event.preventDefault();
  
  const button = event.target;
  const originalText = button.textContent;
  button.textContent = "Exportálás...";
  button.disabled = true;

  try {
    const format = "csv";
    await exportData("/api/products/export", "termekek", null, format);
    alert("Termékek exportálása sikeres!");

  } catch (error) {
    console.error("Export hiba:", error);
    alert(error.message || "Hiba történt az exportálás során.");
  } finally {
    button.textContent = originalText;
    button.disabled = false;
  }
}

async function exportData(endpoint, datasetName, year, format) {
  const token = localStorage.getItem("token");
  
  if (!token) {
    throw new Error("Nincs bejelentkezve!");
  }

  // URL paraméterek összeállítása
  const params = new URLSearchParams({
    format: format
  });

  // Év hozzáadása csak ha van
  if (year) {
    params.append("year", year);
  }

  const url = `${API_BASE_URL}${endpoint}?${params.toString()}`;

  // Fetch hívás (NEM apiFetch!)
  const response = await fetch(url, {
    method: "GET",
    headers: {
      "Authorization": `Bearer ${token}`
    }
  });

  if (!response.ok) {
    if (response.status === 401) {
      localStorage.removeItem("token");
      window.location.href = "login.html";
      throw new Error("Lejárt a munkamenet, kérlek jelentkezz be újra!");
    }
    throw new Error(`Hiba az exportálás során: ${response.status}`);
  }

  // Blob-ként kezeljük a választ
  const blob = await response.blob();
  
  // Fájlnév meghatározása (mindig CSV)
  const fileName = year ? `${datasetName}_${year}.csv` : `${datasetName}.csv`;

  // Fájl letöltése
  downloadBlob(blob, fileName);
}

function downloadBlob(blob, fileName) {
  // Létrehozunk egy linket a blob-ból
  const url = window.URL.createObjectURL(blob);
  const a = document.createElement("a");
  a.style.display = "none";
  a.href = url;
  a.download = fileName;
  
  // Hozzáadjuk a DOM-hoz, kattintunk rá, majd eltávolítjuk
  document.body.appendChild(a);
  a.click();
  
  // Cleanup
  window.URL.revokeObjectURL(url);
  document.body.removeChild(a);
}

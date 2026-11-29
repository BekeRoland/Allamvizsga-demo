import { apiFetch } from "./api.js";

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

  loadCategoriesToSelect();
  loadCategoriesWithProducts();
});

// Segédfüggvény az űrlap törléséhez
window.resetProductCategoryForm = function() {
  document.getElementById("product-category-name").value = "";
}

window.resetProductForm = function() {
  document.getElementById("product-name").value = "";
  document.getElementById("product-price").value = "";
  document.getElementById("product-cost").value = "";
  document.getElementById("category-select").value = "";
}



document
  .getElementById("product-save-btn")
  .addEventListener("click", async (event) => {
    const button = event.target;
    const originalText = button.textContent;
    button.textContent = "Mentés...";
    button.disabled = true;

    const name = document.getElementById("product-name").value.trim();
    const avgPrice = document.getElementById("product-price").value;
    const avgCost = document.getElementById("product-cost").value;
    const categoryId = document.getElementById("category-select").value;

    try {
      if (!name) {
        alert("Kérlek add meg a termék nevét!");
        return;
      }

      await apiFetch("/api/products", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          name,
          categoryId: Number(categoryId),
          avgPrice: Number(avgPrice),
          avgCost: Number(avgCost)
        }),
      });

      alert("Termék sikeresen hozzáadva!");
      resetProductForm();
      loadCategoriesWithProducts();

    } catch (e) {
      if (e.status === 409) {
        alert("Már létezik ilyen nevű termék!");
      } else {
        alert(e.message || "Hiba a termék hozzáadása során.");
      }
    } finally {
      button.textContent = originalText;
      button.disabled = false;
    }
  });









// Termék kategória hozzáadása
document
  .getElementById("category-save-btn")
  .addEventListener("click", async (event) => {
    const button = event.target;
    const originalText = button.textContent;
    button.textContent = "Mentés...";
    button.disabled = true;

    const name = document.getElementById("product-category-name").value.trim();

    try {
      if (!name) {
        alert("Kérlek add meg a kategória nevét!");
        return;
      }
      await apiFetch("/api/product-categories", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({ name }),
      });
      alert("Kategória sikeresen hozzáadva!");
      resetProductCategoryForm();
      loadCategoriesToSelect();
    } catch (e) {
      if (e.status === 409) {
        alert("Már létezik ilyen nevű kategória!");
      } else {
        alert(e.message || "Hiba a kategória hozzáadása során.");
      }
    } finally {
      button.textContent = originalText;
      button.disabled = false;
    }
  });

async function loadCategoriesToSelect() {
    try {
        const response = await apiFetch("/api/product-categories");

        console.log("API response:", response);
        console.log("Array?", Array.isArray(response));

        const categories = Array.isArray(response)
            ? response
            : response.data ?? response.content ?? [];

        const select = document.getElementById("category-select");
        select.innerHTML = '<option value="">Kategória kiválasztása</option>';

        categories.forEach(category => {
            const option = document.createElement("option");
            option.value = category.id;
            option.textContent = category.name;
            select.appendChild(option);
        });

    } catch (e) {
        console.error("Hiba a kategóriák betöltése során:", e);
    }
}

async function loadCategoriesWithProducts() {
    try {
        console.log("=== Kategóriák és termékek betöltése ===");
        
        const categoriesResponse = await apiFetch("/api/product-categories");
        console.log("Categories API response:", categoriesResponse);
        
        const productsResponse = await apiFetch("/api/products");
        console.log("Products API response:", productsResponse);

        const categories = Array.isArray(categoriesResponse)
            ? categoriesResponse
            : categoriesResponse.data ?? categoriesResponse.content ?? [];

        const products = Array.isArray(productsResponse)
            ? productsResponse
            : productsResponse.data ?? productsResponse.content ?? [];

        console.log("Feldolgozott kategóriák:", categories);
        console.log("Feldolgozott termékek:", products);
        
        // Nézzük meg az első termék összes mezőjét
        if (products.length > 0) {
            console.log("Első termék összes mezője:", products[0]);
            console.log("Mezők:", Object.keys(products[0]));
        }

        const container = document.getElementById("categories-container");
        if (!container) {
            console.error("Nincs categories-container elem!");
            return;
        }
        
        container.innerHTML = '';

        if (categories.length === 0) {
            container.innerHTML = '<p class="text-muted">Még nincs kategória az adatbázisban.</p>';
            return;
        }

        categories.forEach(category => {
            console.log(`\n=== Kategória feldolgozás ===`);
            console.log(`Kategória neve: ${category.name}`);
            console.log(`Kategória ID: ${category.id} (típus: ${typeof category.id})`);
            
            const categoryProducts = products.filter(p => {
                const prodCatId = p.category?.id;
                console.log(`  Termék: ${p.name}, category.id: ${prodCatId} (típus: ${typeof prodCatId}), Egyezik? ${prodCatId === category.id}`);
                return prodCatId === category.id;
            });
            
            console.log(`Szűrt termékek száma: ${categoryProducts.length}`, categoryProducts);

            // Megjelenítjük a kategóriát akkor is, ha nincs benne termék
            const categorySection = document.createElement("div");
            categorySection.className = "mb-5";
            categorySection.innerHTML = `
                <h3 class="mb-3">${category.name}</h3>
                <div class="card-grid" id="category-${category.id}"></div>
            `;

            const cardGrid = categorySection.querySelector('.card-grid');

            if (categoryProducts.length === 0) {
                cardGrid.innerHTML = '<p class="text-muted">Nincs még termék ebben a kategóriában.</p>';
            } else {
                categoryProducts.forEach(product => {
                    console.log(`Kártya létrehozása: ${product.name}`);
                    const card = createProductCard(product, category.name);
                    cardGrid.appendChild(card);
                });
            }

            container.appendChild(categorySection);
        });

    } catch (e) {
        console.error("Hiba a kategóriák és termékek betöltése során:", e);
        const container = document.getElementById("categories-container");
        if (container) {
            container.innerHTML = '<p class="text-danger">Hiba történt az adatok betöltése során.</p>';
        }
    }
}

function createProductCard(product, categoryName) {
    const article = document.createElement("article");
    article.className = "data-card";
    article.dataset.productId = product.id;

    const avgProfit = (product.avgPrice || 0) - (product.avgCost || 0);

    article.innerHTML = `
        <header>
            <div>
                <p class="eyebrow text-uppercase mb-1">${categoryName}</p>
                <h3>${product.name}</h3>
            </div>
            <span class="chip">Aktív</span>
        </header>
        <div class="data-card__body">
            <label class="input-field">
                <span>Termék neve</span>
                <input type="text" value="${product.name}" data-field="name">
                <input type="hidden" data-field="categoryId" value="${product.category.id}">
            </label>
            <label class="input-field">
                <span>Átlagos ár (RON)</span>
                <input type="number" step="0.01" value="${product.avgPrice || 0}" data-field="avgPrice">
            </label>
            <label class="input-field">
                <span>Átlagos költség (RON)</span>
                <input type="number" step="0.01" value="${product.avgCost || 0}" data-field="avgCost">
            </label>
            <label class="input-field">
                <span>Átlagos haszon (RON)</span>
                <input type="number" step="0.01" value="${avgProfit.toFixed(2)}" data-field="avgProfit" readonly style="background-color: #f8f9fa; cursor: not-allowed;">
            </label>
            <label class="input-field">
                <span>Profit ráta (%)</span>
                <input type="number" step="0.01" value="${product.avgPrice ? ((avgProfit / product.avgPrice) * 100).toFixed(2) : 0}" data-field="profitRate" readonly style="background-color: #f8f9fa; cursor: not-allowed;">
            </label>
        </div>
        <div class="action-row">
            <button class="btn btn-dark btn-sm" onclick="saveProduct(${product.id})">Mentés</button>
            <button class="btn btn-outline-dark btn-sm text-danger" onclick="deleteProduct(${product.id})">Törlés</button>
        </div>
    `;

    // Real-time haszon és profit ráta frissítés amikor az ár vagy költség változik
    const priceInput = article.querySelector('[data-field="avgPrice"]');
    const costInput = article.querySelector('[data-field="avgCost"]');
    const profitInput = article.querySelector('[data-field="avgProfit"]');
    const profitRateInput = article.querySelector('[data-field="profitRate"]');

    const updateProfit = () => {
        const price = parseFloat(priceInput.value) || 0;
        const cost = parseFloat(costInput.value) || 0;
        const profit = price - cost;
        profitInput.value = profit.toFixed(2);
        
        // Profit ráta számítása (haszon / ár * 100)
        const profitRate = price > 0 ? (profit / price) * 100 : 0;
        profitRateInput.value = profitRate.toFixed(2);
    };

    priceInput.addEventListener('input', updateProfit);
    costInput.addEventListener('input', updateProfit);

    return article;
}

window.saveProduct = async function(productId) {
    const card = document.querySelector(`[data-product-id="${productId}"]`);
    const name = card.querySelector('[data-field="name"]').value.trim();
    const avgPrice = card.querySelector('[data-field="avgPrice"]').value;
    const avgCost = card.querySelector('[data-field="avgCost"]').value;
    const categoryId = card.querySelector('[data-field="categoryId"]').value; // ✅ ÚJ

    try {
        if (!name) {
            alert("Kérlek add meg a termék nevét!");
            return;
        }

        await apiFetch(`/api/products/${productId}`, {
            method: "PATCH",
            body: JSON.stringify({
                name,
                categoryId: Number(categoryId), // ✅ KÖTELEZŐ
                avgPrice: avgPrice ? Number(avgPrice) : null,
                avgCost: avgCost ? Number(avgCost) : null,
                isActive: true 
            }),
        });

        alert("Termék sikeresen frissítve!");
        loadCategoriesWithProducts();

    } catch (e) {
        if (e.status === 409) {
            alert("Már létezik ilyen nevű termék!");
        } else {
            alert(e.message || "Hiba a termék frissítése során.");
        }
    }
};


window.deleteProduct = async function(productId) {
    if (!confirm("Biztosan törölni szeretnéd ezt a terméket?")) return;

    try {
        await apiFetch(`/api/products/${productId}`, {
            method: "DELETE"
        });
        alert("Termék sikeresen törölve!");
        loadCategoriesWithProducts();
    } catch (e) {
        alert(e.message || "Hiba a termék törlése során.");
    }
};


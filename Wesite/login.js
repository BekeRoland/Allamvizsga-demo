const container = document.getElementById("container");
const registerBtn = document.getElementById("register");
const loginBtn = document.getElementById("login");

function isValidEmail(email) {
  return /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email);
}

function validatePassword(password) {
  const minLength = 8;
  const hasUpperCase = /[A-Z]/.test(password);
  const hasLowerCase = /[a-z]/.test(password);
  const hasNumber = /[0-9]/.test(password);
  return password.length >= minLength && hasUpperCase && hasLowerCase && hasNumber;
}

registerBtn.addEventListener("click", () => {
  container.classList.add("active");
});

loginBtn.addEventListener("click", () => {
  container.classList.remove("active");
});

// Regisztráció - NE tárolj tokent, csak üzenet
document.getElementById("registerbt").addEventListener("click", async (e) => {
  e.preventDefault();
  const vezNev = document.getElementById("vez-nev").value;
  const kerNev = document.getElementById("ker-nev").value;
  const email = document.getElementById("email").value;
  const jelszo = document.getElementById("jelszo").value;

  if (!isValidEmail(email)) {
    alert("Kérlek valós email címet adj meg!");
    return;
  }

  if (!validatePassword(jelszo)) {
    alert("A jelszónak legalább 8 karakter hosszúnak kell lennie, és tartalmaznia kell nagybetűt, kisbetűt és számot!");
    return;
  }

  const body = {
    firstName: vezNev,
    lastName: kerNev,
    email: email,
    password: jelszo,
  };

  try {
    const response = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/register", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });

    const data = await response.json();

    if (response.ok) {
      // NE tárold a tokent - csak üzenetet mutass
      alert("Regisztráció sikeres! Ellenőrizd az email fiókodat és kattints a megerősítő linkre!");
      container.classList.remove("active");
      // NE irányítsd át index.html-re
    } else {
      alert("Hiba: " + (data.message || "Ismeretlen hiba"));
    }
  } catch (err) {
    alert("Hiba a regisztráció során! Ellenőrizd az adatokat és próbáld újra.");
  }
});

// Bejelentkezés
document.getElementById("loginbt").addEventListener("click", async (e) => {
  e.preventDefault();
  const email = document.getElementById("login-email").value;
  const jelszo = document.getElementById("login-jelszo").value;

  const body = {
    email: email,
    password: jelszo,
  };
  try {
    const response = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/authenticate", {
      method: "POST",
      headers: { "Content-Type": "application/json" },
      body: JSON.stringify(body),
    });

    if (response.ok) {
      const data = await response.json();
      localStorage.setItem("token", data.token);
      alert("Sikeres bejelentkezés!");
      window.location.href = "index.html";
    } else {
      const errorData = await response.json();
      alert("Hiba: " + (errorData.message || "Hibás email vagy jelszó. Ha még nem erősítetted meg az email címedet, ellenőrizd a postafiókodat!"));
    }
  } catch (err) {
    alert("Hiba a bejelentkezés során! Ellenőrizd, hogy helyesek-e az adatok és próbáld újra.");
  }
});

// Email verifikáció kezelése (backend átirányítás után)
const urlParams = new URLSearchParams(window.location.search);
const verified = urlParams.get('verified');

if (verified === 'true') {
  const messageDiv = document.createElement('div');
  messageDiv.id = 'verify-message';
  messageDiv.textContent = 'Email cím sikeresen megerősítve! Most már bejelentkezhetsz.';
  messageDiv.style.cssText = 'position: fixed; top: 20px; left: 50%; transform: translateX(-50%); padding: 15px 30px; background: #d4edda; border: 2px solid #28a745; border-radius: 8px; z-index: 9999; font-weight: bold; box-shadow: 0 4px 6px rgba(0,0,0,0.1); color: #155724;';
  document.body.appendChild(messageDiv);

  window.history.replaceState({}, document.title, 'login.html');

  setTimeout(() => {
    messageDiv.remove();
  }, 5000);
} else if (verified === 'false') {
  const messageDiv = document.createElement('div');
  messageDiv.id = 'verify-message';
  messageDiv.textContent = 'Hiba az email megerősítése során! A link lejárt vagy érvénytelen.';
  messageDiv.style.cssText = 'position: fixed; top: 20px; left: 50%; transform: translateX(-50%); padding: 15px 30px; background: #f8d7da; border: 2px solid #dc3545; border-radius: 8px; z-index: 9999; font-weight: bold; box-shadow: 0 4px 6px rgba(0,0,0,0.1); color: #721c24;';
  document.body.appendChild(messageDiv);

  window.history.replaceState({}, document.title, 'login.html');

  setTimeout(() => {
    messageDiv.remove();
  }, 5000);
}
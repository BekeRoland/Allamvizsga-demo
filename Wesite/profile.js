// Enhanced error handling for profile.js

if (!localStorage.getItem('token')) {
  alert('Nincs érvényes token! Kérlek jelentkezz be.');
  window.location.href = 'login.html';
}

document.getElementById('logout').addEventListener('click', () => {
    localStorage.removeItem('token');
    window.location.href = 'login.html';
});

function validatePassword(password) {
  const minLength = 8;
  const hasUpperCase = /[A-Z]/.test(password);
  const hasLowerCase = /[a-z]/.test(password);
  const hasNumber = /[0-9]/.test(password);
  return password.length >= minLength && hasUpperCase && hasLowerCase && hasNumber;
}

// Password toggle functionality
document.addEventListener('DOMContentLoaded', () => {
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

  const toggleButtons = document.querySelectorAll('.password-toggle');

  toggleButtons.forEach(button => {
    button.addEventListener('click', () => {
      const targetId = button.getAttribute('data-target');
      const passwordInput = document.getElementById(targetId);

      if (passwordInput.type === 'password') {
        passwordInput.type = 'text';
        button.textContent = 'Hide';
      } else {
        passwordInput.type = 'password';
        button.textContent = 'Show';
      }
    });
  });
});


async function loadUser(){
  const token = localStorage.getItem('token');

  console.log('Loading user data...');
  console.log('Token exists:', !!token);

  try {
    const response = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/me", {
      method: 'GET',
      headers: {
        "Authorization": "Bearer " + token,
        "Content-Type": "application/json"
      }
    });

    console.log('Response status:', response.status);

    if(!response.ok){
      if (response.status === 401 || response.status === 403) {
        alert("A token lejárt vagy érvénytelen. Kérlek jelentkezz be újra!");
        localStorage.removeItem('token');
        window.location.href = 'login.html';
        return;
      }

      const errorText = await response.text();
      console.error('Error response:', errorText);
      alert("Hiba a felhasználói adatok lekérése során: " + errorText);
      return;
    }

    const user = await response.json();
    console.log('User data loaded:', user);

    document.querySelector('#full-name').value = (user.firstName || '') + ' ' + (user.lastName || '');
    document.querySelector('#email').value = user.email || '';
    document.querySelector('#tel').value = user.phoneNumber || '';
    document.querySelector('#comment').value = user.comment || '';

  } catch (error) {
    console.error('Fetch error:', error);
    alert("Hiba a felhasználói adatok lekérése során! Ellenőrizd, hogy a backend elérhető-e.");
  }
}

loadUser();
loadProfileImage();

document.getElementById('change-passwd').addEventListener('click', async () => {
    const oldPasswd = document.getElementById('old-passwd').value;
    const newPasswd = document.getElementById('new-passwd').value;
    const confirmPasswd = document.getElementById('confirm-passwd').value;

    if (!validatePassword(newPasswd)) {
        alert("Az új jelszónak legalább 8 karakter hosszúnak kell lennie, és tartalmaznia kell nagybetűt, kisbetűt és számot!");
        return;
    }

    const token = localStorage.getItem('token');

    if (newPasswd !== confirmPasswd) {
        alert("Az új jelszó és a megerősítés nem egyezik!");
        return;
    }
    if (oldPasswd === newPasswd) {
        alert("Az új jelszó nem lehet ugyanaz, mint a régi jelszó!");
        return;
    }

    const body = {
        oldPassword: oldPasswd,
        newPassword: newPasswd
    };

    const res = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/change-password", {
        method: 'POST',
        headers: {
            "Content-Type": "application/json",
            "Authorization": "Bearer " + token
        },
        body: JSON.stringify(body)
    });

    const data = await res.text();

    if (res.ok) {
        alert("Jelszó sikeresen frissítve!");
    } else {
        alert("Hiba a jelszó frissítése során: " + data);
    }
});



document.getElementById('delete').addEventListener('click', async () => {
    const confirmation = confirm("Biztosan törölni szeretnéd a fiókodat? Ez a művelet visszafordíthatatlan.");
    if (!confirmation) return;

    const token = localStorage.getItem('token');

    const body = {
        email: document.getElementById('email').value,
        password: prompt("Add meg a jelszavad a törléshez:")
    };

    const res = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/delete-account", {
        method: 'DELETE',
        headers: {
            "Authorization": "Bearer " + token,
            "Content-Type": "application/json"
        },
        body: JSON.stringify(body)
    });

    if (res.ok) {
        alert("Fiók sikeresen törölve!");
        localStorage.removeItem('token');
        window.location.href = 'login.html';
    } else {
        const data = await res.text();
        alert("Hiba a fiók törlése során: " + data);
    }
});


document.getElementById('save-button').addEventListener('click', async () => {
    const comment = document.getElementById('comment').value;
    const telephone = document.getElementById('tel').value;

    const token = localStorage.getItem('token');

    const body = {
        comment: comment,
        phoneNumber: telephone
    };

    const res = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/set-data", {
        method: 'POST',
        headers: {
            "Content-Type": "application/json",
            "Authorization": "Bearer " + token
        },
        body: JSON.stringify(body)

    });

    if (res.ok) {
        alert("Adatok sikeresen frissítve!");
    } else {
        const data = await res.text();
        alert("Hiba az adatok frissítése során: " + data);
    }
});


document.getElementById('profile-picture').addEventListener('change', async (event) => {
    const file = event.target.files[0];

    if (!file) {
        return;
    }
    const token = localStorage.getItem('token');

    const formData = new FormData();
    formData.append('profilePicture', file);
    const res = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/set-image", {
        method: 'POST',
        headers: {
            "Authorization": "Bearer " + token
        },
        body: formData
    });
    if (res.ok) {
        alert("Profilkép sikeresen frissítve!");
        await loadProfileImage();
    } else {
        const data = await res.text();
        alert("Hiba a profilkép frissítése során: " + data);
    }
});

async function loadProfileImage() {
    const token = localStorage.getItem('token');

    try {
        const res = await fetch(window.APP_CONFIG.apiBaseUrl + "/api/v1/auth/get-image", {
            method: "GET",
            headers: {
                "Authorization": "Bearer " + token
            }
        });

        if (!res.ok) {
            console.log("Nincs profilkép vagy nem elérhető.");
            return;
        }

        const blob = await res.blob();
        const imageUrl = URL.createObjectURL(blob);
        document.querySelector('#profile-pic-img').src = imageUrl;
    } catch (error) {
        console.error('Error loading profile image:', error);
    }
}

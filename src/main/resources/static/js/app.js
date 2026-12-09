document.addEventListener("DOMContentLoaded", () => {
  // Sidebar toggle (desktop collapse + mobile drawer)
  const sidebar = document.getElementById("appSidebar");
  const backdrop = document.getElementById("sidebarBackdrop");
  const toggleBtn = document.getElementById("sidebarToggleBtn");

  if (toggleBtn && sidebar) {
    toggleBtn.addEventListener("click", () => {
      if (window.innerWidth < 992) {
        sidebar.classList.toggle("mobile-open");
        if (backdrop) backdrop.classList.toggle("show");
      } else {
        sidebar.classList.toggle("collapsed");
      }
    });
  }
  if (backdrop && sidebar) {
    backdrop.addEventListener("click", () => {
      sidebar.classList.remove("mobile-open");
      backdrop.classList.remove("show");
    });
  }

  // Client-side table search filter for elements with data-table-filter
  document.querySelectorAll("[data-table-filter]").forEach((input) => {
    const targetSelector = input.getAttribute("data-table-filter");
    const table = document.querySelector(targetSelector);
    if (!table) return;
    input.addEventListener("input", () => {
      const term = input.value.trim().toLowerCase();
      table.querySelectorAll("tbody tr").forEach((row) => {
        const text = row.textContent.toLowerCase();
        row.style.display = text.includes(term) ? "" : "none";
      });
    });
  });

  // Form submission loading indicators
  document.querySelectorAll("form[data-loading-form]").forEach((form) => {
    form.addEventListener("submit", () => {
      const btn = form.querySelector('button[type="submit"]');
      if (btn && !btn.disabled) {
        btn.disabled = true;
        const original = btn.innerHTML;
        btn.setAttribute("data-original-html", original);
        btn.innerHTML = '<span class="spinner-border spinner-border-sm me-2" role="status" aria-hidden="true"></span>Processing...';
      }
    });
  });

  // Confirmation modal handler for destructive or critical actions
  const confirmModalEl = document.getElementById("globalConfirmModal");
  if (confirmModalEl && window.bootstrap) {
    const confirmModal = new bootstrap.Modal(confirmModalEl);
    const confirmMsg = document.getElementById("globalConfirmMessage");
    const confirmProceedBtn = document.getElementById("globalConfirmProceedBtn");
    let pendingForm = null;

    document.querySelectorAll("form[data-confirm]").forEach((form) => {
      form.addEventListener("submit", (e) => {
        if (form.getAttribute("data-confirmed") === "true") {
          return;
        }
        e.preventDefault();
        pendingForm = form;
        if (confirmMsg) {
          confirmMsg.textContent = form.getAttribute("data-confirm") || "Confirm this action?";
        }
        confirmModal.show();
      });
    });

    if (confirmProceedBtn) {
      confirmProceedBtn.addEventListener("click", () => {
        if (pendingForm) {
          pendingForm.setAttribute("data-confirmed", "true");
          confirmModal.hide();
          pendingForm.submit();
        }
      });
    }
  }
});

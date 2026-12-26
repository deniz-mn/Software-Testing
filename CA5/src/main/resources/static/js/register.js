(function () {
    const form = document.getElementById('register-form');
    if (!form || !window.ScreenLogValidation) return;

    form.addEventListener('submit', function (event) {
        const result = window.ScreenLogValidation.validateRegistration({
            displayName: form.elements.displayName.value,
            email: form.elements.email.value,
            password: form.elements.password.value
        });
        const errorBox = document.getElementById('register-error');
        errorBox.textContent = result.errors.join(' ');
        if (!result.isValid) event.preventDefault();
    });
})();

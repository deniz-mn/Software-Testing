(function (root) {
    function isValidEmail(email) {
        return typeof email === 'string' && /^[^\s@]+@[^\s@]+\.[^\s@]+$/.test(email.trim());
    }

    function validateRegistration(formData) {
        const errors = [];
        const displayName = formData && typeof formData.displayName === 'string' ? formData.displayName.trim() : '';
        const email = formData && typeof formData.email === 'string' ? formData.email.trim() : '';
        const password = formData && typeof formData.password === 'string' ? formData.password : '';

        if (!displayName) errors.push('Please enter your name.');
        if (!isValidEmail(email)) errors.push('Please enter a valid email address.');
        if (password.length < 8) errors.push('Password must contain at least 8 characters.');
        return { isValid: errors.length === 0, errors };
    }

    const api = { isValidEmail, validateRegistration };
    if (typeof module !== 'undefined' && module.exports) module.exports = api;
    if (root) root.ScreenLogValidation = api;
})(typeof window !== 'undefined' ? window : globalThis);

const { isValidEmail, validateRegistration } = require('../../src/main/resources/static/js/validation.js');

const NAME_ERROR = 'Please enter your name.';
const EMAIL_ERROR = 'Please enter a valid email address.';
const PASSWORD_ERROR = 'Password must contain at least 8 characters.';

const validForm = { displayName: 'Sara', email: 'sara@example.com', password: 'secret-123' };

describe('isValidEmail', () => {
    test.each([
        'sara@example.com',
        'first.last+tag@mail.example.org',
        '  sara@example.com  '
    ])('accepts the valid address %j', (email) => {
        expect(isValidEmail(email)).toBe(true);
    });

    test.each([
        'plain-text',
        'sara@',
        '@example.com',
        'sara@example',
        'sara@@example.com',
        'sa ra@example.com'
    ])('rejects the malformed address %j', (email) => {
        expect(isValidEmail(email)).toBe(false);
    });

    test.each([[''], ['   '], [null], [undefined], [42]])('rejects the empty or non-string value %p', (email) => {
        expect(isValidEmail(email)).toBe(false);
    });
});

describe('validateRegistration', () => {
    test('accepts a complete valid registration form', () => {
        expect(validateRegistration(validForm)).toEqual({ isValid: true, errors: [] });
    });

    test.each(['', '   '])('reports only the name when it is %j', (displayName) => {
        expect(validateRegistration({ ...validForm, displayName }))
            .toEqual({ isValid: false, errors: [NAME_ERROR] });
    });

    test('reports only the email when it is invalid', () => {
        expect(validateRegistration({ ...validForm, email: 'not-an-email' }))
            .toEqual({ isValid: false, errors: [EMAIL_ERROR] });
    });

    test('rejects a password of 7 characters and accepts one of 8', () => {
        expect(validateRegistration({ ...validForm, password: '1234567' }))
            .toEqual({ isValid: false, errors: [PASSWORD_ERROR] });
        expect(validateRegistration({ ...validForm, password: '12345678' }))
            .toEqual({ isValid: true, errors: [] });
    });

    test('reports missing name, invalid email, and short password together', () => {
        expect(validateRegistration({ displayName: '', email: 'wrong', password: 'short' }))
            .toEqual({ isValid: false, errors: [NAME_ERROR, EMAIL_ERROR, PASSWORD_ERROR] });
    });

    test.each([[{}], [null], [undefined]])('reports every error for the empty input %p', (formData) => {
        expect(validateRegistration(formData))
            .toEqual({ isValid: false, errors: [NAME_ERROR, EMAIL_ERROR, PASSWORD_ERROR] });
    });

    test('reports only the missing fields of an incomplete object', () => {
        expect(validateRegistration({ displayName: 'Sara' }))
            .toEqual({ isValid: false, errors: [EMAIL_ERROR, PASSWORD_ERROR] });
    });
});

import React from 'react';
import { render, screen } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import LoginForm from '../../js/react/LoginForm';

describe('LoginForm component', () => {
    function setup() {
        const onSubmit = jest.fn();
        render(<LoginForm onSubmit={onSubmit} />);
        return {
            onSubmit,
            user: userEvent.setup(),
            emailInput: screen.getByLabelText('Email'),
            passwordInput: screen.getByLabelText('Password'),
            submitButton: screen.getByRole('button', { name: 'Log in' })
        };
    }

    test('renders the email, password, and submit controls', () => {
        const { emailInput, passwordInput, submitButton } = setup();

        expect(emailInput).toBeVisible();
        expect(emailInput).toHaveAttribute('type', 'email');
        expect(emailInput).toHaveValue('');
        expect(passwordInput).toBeVisible();
        expect(passwordInput).toHaveAttribute('type', 'password');
        expect(passwordInput).toHaveValue('');
        expect(submitButton).toBeVisible();
        expect(submitButton).toBeEnabled();
    });

    test('shows what the user types and does not submit while typing', async () => {
        const { user, onSubmit, emailInput, passwordInput } = setup();

        await user.type(emailInput, 'sara@example.com');
        await user.type(passwordInput, 'secret-123');

        expect(emailInput).toHaveValue('sara@example.com');
        expect(passwordInput).toHaveValue('secret-123');
        expect(onSubmit).not.toHaveBeenCalled();
    });

    test('submits the entered credentials through the onSubmit callback', async () => {
        const { user, onSubmit, emailInput, passwordInput, submitButton } = setup();

        await user.type(emailInput, 'sara@example.com');
        await user.type(passwordInput, 'secret-123');
        await user.click(submitButton);

        expect(onSubmit).toHaveBeenCalledTimes(1);
        expect(onSubmit).toHaveBeenCalledWith({ email: 'sara@example.com', password: 'secret-123' });
    });

    test('submits when the user presses Enter in the password field', async () => {
        const { user, onSubmit, emailInput, passwordInput } = setup();

        await user.type(emailInput, 'sara@example.com');
        await user.type(passwordInput, 'secret-123{Enter}');

        expect(onSubmit).toHaveBeenCalledTimes(1);
        expect(onSubmit).toHaveBeenCalledWith({ email: 'sara@example.com', password: 'secret-123' });
    });

    test.each([
        ['both fields are', '', ''],
        ['the email is', '', 'secret-123'],
        ['the password is', 'sara@example.com', '']
    ])('does not submit when %s empty', async (_description, email, password) => {
        const { user, onSubmit, emailInput, passwordInput, submitButton } = setup();

        if (email) await user.type(emailInput, email);
        if (password) await user.type(passwordInput, password);
        await user.click(submitButton);

        expect(onSubmit).not.toHaveBeenCalled();
    });
});

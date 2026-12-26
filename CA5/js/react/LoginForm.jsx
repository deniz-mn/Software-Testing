import React, { useState } from 'react';

export default function LoginForm({ onSubmit }) {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');

    function handleSubmit(event) {
        event.preventDefault();
        if (!email.trim() || !password) return;
        if (typeof onSubmit === 'function') onSubmit({ email: email.trim(), password });
    }

    return (
        <form aria-label="Login form" onSubmit={handleSubmit}>
            <label htmlFor="react-login-email">Email</label>
            <input
                id="react-login-email"
                name="email"
                type="email"
                autoComplete="email"
                value={email}
                onChange={(event) => setEmail(event.target.value)}
            />
            <label htmlFor="react-login-password">Password</label>
            <input
                id="react-login-password"
                name="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
            />
            <button type="submit">Log in</button>
        </form>
    );
}

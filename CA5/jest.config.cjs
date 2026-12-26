module.exports = {
    testEnvironment: 'jsdom',
    roots: ['<rootDir>/js-tests'],
    testMatch: ['**/*.test.js', '**/*.test.jsx'],
    transform: { '^.+\\.[jt]sx?$': 'babel-jest' },
    setupFilesAfterEnv: ['@testing-library/jest-dom'],
    clearMocks: true,
    restoreMocks: true
};

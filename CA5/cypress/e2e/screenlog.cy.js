const byCy = (name) => `[data-cy="${name}"]`;

// Tomcat appends ";jsessionid=..." to the first redirect of a new session, so it is ignored here.
const pathShouldBe = (path) => cy.location('pathname')
    .should((pathname) => expect(pathname.split(';')[0]).to.eq(path));

describe('ScreenLog main user journey', () => {
    it('registers, logs in, searches, views details, and updates a watchlist item', () => {
        const user = {
            name: 'Cypress User',
            email: `cypress-${Date.now()}-${Cypress._.random(1e6)}@example.com`,
            password: 'secret-123'
        };
        const arrivalCard = `${byCy('movie-card')}[data-title-id="arrival"]`;
        const arrivalItem = `${byCy('watchlist-item')}[data-title-id="arrival"]`;

        cy.log('1. Register');
        cy.visit('/register');
        cy.get(byCy('name-input')).type(user.name);
        cy.get(byCy('email-input')).type(user.email);
        cy.get(byCy('password-input')).type(user.password);
        cy.get(byCy('register-submit')).click();
        pathShouldBe('/catalog');
        cy.contains('Your account is ready.').should('be.visible');
        cy.contains(`Hi, ${user.name}`).should('be.visible');

        cy.log('2. Log out and log in again');
        cy.get(byCy('logout-button')).click();
        pathShouldBe('/login');
        cy.visit('/watchlist');
        pathShouldBe('/login');
        cy.get(byCy('email-input')).type(user.email);
        cy.get(byCy('password-input')).type(user.password);
        cy.get(byCy('login-submit')).click();
        pathShouldBe('/catalog');
        cy.contains(`Hi, ${user.name}`).should('be.visible');
        cy.get(byCy('logout-button')).should('be.visible');

        cy.log('3. Search');
        cy.get(byCy('movie-card')).should('have.length.greaterThan', 1);
        cy.get(byCy('search-input')).type('Arrival');
        cy.get(byCy('search-submit')).click();
        cy.location('search').should('include', 'q=Arrival');
        cy.get(byCy('movie-card')).should('have.length', 1);
        cy.get(arrivalCard).should('contain.text', 'Arrival');

        cy.log('4. Quick view');
        cy.intercept('GET', '/api/titles/arrival').as('titleDetails');
        cy.get(arrivalCard).find(byCy('details-button')).click();
        cy.wait('@titleDetails').then(({ response }) => {
            expect(response.statusCode).to.eq(200);
            const details = response.body;
            expect(details.title).to.eq('Arrival');
            cy.get(byCy('dialog-title')).should('be.visible').and('have.text', details.title);
            // These elements have no data-cy attribute, so their stable ids are used.
            cy.get('#dialog-meta').should('be.visible')
                .and('contain.text', details.genre)
                .and('contain.text', String(details.releaseYear))
                .and('contain.text', String(details.runtimeMinutes));
            cy.get('#dialog-synopsis').should('be.visible').and('have.text', details.synopsis);
            cy.get('#dialog-director').should('be.visible').and('contain.text', details.creator);
        });
        cy.get(byCy('dialog-close')).click();
        cy.get(byCy('dialog-title')).should('not.be.visible');

        cy.log('5. Add to the watchlist');
        cy.get(arrivalCard).find(byCy('add-watchlist-button')).click();
        cy.contains('Added to your watchlist.').should('be.visible');
        cy.get(arrivalCard).find(byCy('add-watchlist-button'))
            .should('be.disabled').and('contain.text', 'In watchlist');
        cy.get(byCy('watchlist-link')).click();
        pathShouldBe('/watchlist');
        cy.get(byCy('watchlist-item')).should('have.length', 1);
        cy.get(arrivalItem).should('contain.text', 'Arrival');
        cy.get(arrivalItem).find(byCy('status-select')).should('have.value', 'PLAN_TO_WATCH');

        cy.log('6. Change the status to COMPLETED');
        cy.get(arrivalItem).find(byCy('status-select')).select('COMPLETED');
        cy.get(arrivalItem).find(byCy('save-status-button')).click();
        cy.contains('Watch status updated.').should('be.visible');
        cy.get(arrivalItem).find(byCy('status-select')).should('have.value', 'COMPLETED');
        // A fresh request proves that the value was stored on the server, not only shown in the form.
        cy.visit('/watchlist');
        cy.get(arrivalItem).find(byCy('status-select')).should('have.value', 'COMPLETED')
            .find('option:selected').should('have.text', 'Completed');
    });
});

const { fetchTitleDetails } = require('../../src/main/resources/static/js/title-api.js');

describe('fetchTitleDetails', () => {
    const originalFetch = global.fetch;
    const arrival = { id: 'arrival', title: 'Arrival', releaseYear: 2016 };

    // No test reaches a server: the global fetch is replaced by a Jest mock.
    beforeEach(() => {
        global.fetch = jest.fn().mockResolvedValue({
            ok: true,
            status: 200,
            json: jest.fn().mockResolvedValue(arrival)
        });
    });

    afterEach(() => {
        global.fetch = originalFetch;
    });

    test('calls the title endpoint once and returns the response body', async () => {
        await expect(fetchTitleDetails('arrival')).resolves.toEqual(arrival);

        expect(global.fetch).toHaveBeenCalledTimes(1);
        expect(global.fetch).toHaveBeenCalledWith('/api/titles/arrival', {
            headers: { Accept: 'application/json' }
        });
    });

    test('uses the injected fetch implementation instead of the global one', async () => {
        const injectedFetch = jest.fn().mockResolvedValue({
            ok: true,
            status: 200,
            json: async () => ({ id: 'dark' })
        });

        await expect(fetchTitleDetails('dark', injectedFetch)).resolves.toEqual({ id: 'dark' });

        expect(injectedFetch).toHaveBeenCalledTimes(1);
        expect(global.fetch).not.toHaveBeenCalled();
    });

    test('URL-encodes the title id before making the request', async () => {
        await fetchTitleDetails('a/b c?d&é');

        expect(global.fetch).toHaveBeenCalledTimes(1);
        expect(global.fetch).toHaveBeenCalledWith('/api/titles/a%2Fb%20c%3Fd%26%C3%A9', expect.any(Object));
    });

    test.each([
        [404, 'Title not found.'],
        [500, 'Could not load title details.']
    ])('throws a useful error for a %i response without reading its body', async (status, message) => {
        const json = jest.fn();
        global.fetch.mockResolvedValue({ ok: false, status, json });

        await expect(fetchTitleDetails('missing')).rejects.toThrow(message);

        expect(global.fetch).toHaveBeenCalledTimes(1);
        expect(json).not.toHaveBeenCalled();
    });

    test('passes a network failure on to the caller', async () => {
        global.fetch.mockRejectedValue(new TypeError('Failed to fetch'));

        await expect(fetchTitleDetails('arrival')).rejects.toThrow('Failed to fetch');
    });

    test.each([[''], [null], [undefined], [42], [{}]])(
        'rejects the empty or invalid title id %p without making a request',
        async (titleId) => {
            await expect(fetchTitleDetails(titleId)).rejects.toThrow('A title id is required.');

            expect(global.fetch).not.toHaveBeenCalled();
        }
    );
});

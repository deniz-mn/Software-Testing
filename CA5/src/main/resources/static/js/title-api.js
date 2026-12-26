(function (root) {
    async function fetchTitleDetails(titleId, fetchImplementation) {
        const request = fetchImplementation || (typeof fetch === 'function' ? fetch : null);
        if (!request) throw new Error('Fetch is not available in this environment.');
        if (!titleId || typeof titleId !== 'string') throw new Error('A title id is required.');

        const response = await request('/api/titles/' + encodeURIComponent(titleId), {
            headers: { Accept: 'application/json' }
        });
        if (!response.ok) throw new Error(response.status === 404 ? 'Title not found.' : 'Could not load title details.');
        return response.json();
    }

    const api = { fetchTitleDetails };
    if (typeof module !== 'undefined' && module.exports) module.exports = api;
    if (root) root.ScreenLogTitleApi = api;
})(typeof window !== 'undefined' ? window : globalThis);

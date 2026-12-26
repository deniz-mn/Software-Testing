(function () {
    const dialog = document.getElementById('movie-dialog');
    if (!dialog || !window.ScreenLogTitleApi) return;

    const titleElement = document.getElementById('dialog-title');
    const meta = document.getElementById('dialog-meta');
    const synopsis = document.getElementById('dialog-synopsis');
    const creator = document.getElementById('dialog-director');
    const error = document.getElementById('dialog-error');

    document.querySelectorAll('.movie-details-button').forEach(function (button) {
        button.addEventListener('click', async function () {
            error.textContent = '';
            titleElement.textContent = 'Loading…';
            meta.textContent = '';
            synopsis.textContent = '';
            creator.textContent = '';
            dialog.showModal();
            try {
                const details = await window.ScreenLogTitleApi.fetchTitleDetails(button.dataset.titleId);
                titleElement.textContent = details.title;
                meta.textContent = details.contentType + ' · ' + details.genre + ' · ' + details.releaseYear + ' · ' + details.runtimeMinutes + (details.contentType === 'TV Show' ? ' min / ep' : ' min') + ' · ★ ' + details.rating;
                synopsis.textContent = details.synopsis;
                creator.textContent = 'Director / creator: ' + details.creator;
            } catch (exception) {
                titleElement.textContent = 'Details unavailable';
                error.textContent = exception.message;
            }
        });
    });

    const closeButton = dialog.querySelector('.dialog-close');
    closeButton.addEventListener('click', function () { dialog.close(); });
    dialog.addEventListener('click', function (event) {
        if (event.target === dialog) dialog.close();
    });
})();

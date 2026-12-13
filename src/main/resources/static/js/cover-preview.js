// Mostra a capa na hora em que a URL é digitada, colada ou preenchida por outro script.

const coverInput = document.getElementById('coverUrl');
const coverPreview = document.getElementById('cover-preview');
const coverStatus = document.getElementById('cover-status');

function showCover() {
    const url = coverInput.value.trim();
    const valid = /^https?:\/\/\S+$/.test(url);
    coverPreview.hidden = true;
    coverStatus.textContent = !url ? 'Sem capa' : valid ? 'Carregando…' : 'Link inválido';
    if (valid) {
        coverPreview.src = url;
    } else {
        coverPreview.removeAttribute('src');
    }
}

coverPreview.addEventListener('load', () => {
    coverPreview.hidden = false;
});
coverPreview.addEventListener('error', () => {
    coverStatus.textContent = 'A imagem não abriu';
});
coverInput.addEventListener('input', showCover);
showCover();

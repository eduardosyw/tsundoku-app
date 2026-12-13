// Formulário de livro: preenche os campos com um resultado da busca e mostra a capa na hora.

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

// O botão "Usar" traz um data-* para cada campo: data-page-count preenche #pageCount.
// O que a busca não encontrou continua como estava.
document.getElementById('search-results').addEventListener('click', event => {
    const button = event.target.closest('[data-fill-form]');
    if (!button) {
        return;
    }
    for (const [field, value] of Object.entries(button.dataset)) {
        const input = document.getElementById(field);
        if (input && value) {
            input.value = value;
        }
    }
    showCover();
    document.getElementById('search-results').replaceChildren();
    document.getElementById('title').focus();
});

// Formulário de livro: preenche os campos com um resultado da busca.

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
            input.dispatchEvent(new Event('input'));
        }
    }
    document.getElementById('search-results').replaceChildren();
    document.getElementById('title').focus();
});

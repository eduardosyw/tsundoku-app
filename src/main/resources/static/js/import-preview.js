// Prévia da importação: mostra quantas sugestões faltam e avisa se a lista for salva antes da hora.

const importForm = document.getElementById('import-form');
const progress = document.getElementById('import-progress');

function countPending() {
    return importForm.querySelectorAll('[data-pending]').length;
}

function showProgress() {
    const pending = countPending();
    progress.textContent = pending === 0 ? ''
        : pending === 1 ? 'Buscando sugestões: falta 1 livro.'
        : `Buscando sugestões: faltam ${pending} livros.`;
}

document.body.addEventListener('htmx:afterSettle', showProgress);
showProgress();

importForm.addEventListener('submit', event => {
    if (countPending() > 0 && !confirm('Ainda há sugestões sendo buscadas. Os livros que faltam entrarão sem capa. Importar assim mesmo?')) {
        event.preventDefault();
    }
});

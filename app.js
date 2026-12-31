'use strict';

// Потвърждение преди действие, което не може да се върне.
document.addEventListener('submit', (event) => {
  const question = event.target.dataset.confirm;
  if (question && !window.confirm(question)) {
    event.preventDefault();
  }
});

document.querySelectorAll('[data-print]').forEach((button) =>
  button.addEventListener('click', () => window.print()));

// Форма за събитие: добавяне и премахване на видове места.
const categories = document.querySelector('[data-categories]');
if (categories) {
  const template = document.querySelector('#category-template');

  // Spring попълва списъка по индекс, затова след премахване номерата се подреждат наново.
  const renumber = () => {
    const rows = [...categories.querySelectorAll('.category')];
    rows.forEach((row, index) => {
      row.querySelectorAll('[name], [id], [for]').forEach((element) => {
        for (const attribute of ['name', 'id', 'for']) {
          const value = element.getAttribute(attribute);
          if (value) {
            element.setAttribute(attribute, value.replace(/categories(\[)?(\d+|N)/, `categories$1${index}`));
          }
        }
      });
      row.querySelector('.remove').hidden = rows.length === 1;
    });
  };

  document.querySelector('[data-add-category]').addEventListener('click', () => {
    categories.append(template.content.cloneNode(true));
    renumber();
    categories.lastElementChild.querySelector('input:not([type=hidden])').focus();
  });
  categories.addEventListener('click', (event) => {
    if (event.target.closest('.remove')) {
      event.target.closest('.category').remove();
      renumber();
    }
  });
  categories.addEventListener('change', (event) => {
    if (event.target.matches('[data-seated-choice]')) {
      event.target.closest('.category').dataset.seated = event.target.value;
    }
  });
  renumber();
}

// Продажба: брой избрани места и обща сума; не позволява повече от ограничението.
const saleForm = document.querySelector('[data-sale]');
if (saleForm) {
  const limit = Number(saleForm.dataset.limit);
  const money = new Intl.NumberFormat('bg-BG', { minimumFractionDigits: 2, maximumFractionDigits: 2 });

  const refresh = () => {
    let count = 0;
    let total = 0;
    const labels = [];
    saleForm.querySelectorAll('input[name=seats]:checked').forEach((seat) => {
      count += 1;
      total += Number(seat.dataset.price);
      labels.push(seat.dataset.label);
    });
    saleForm.querySelectorAll('input[data-quantity]').forEach((input) => {
      const quantity = Math.max(0, Number(input.value) || 0);
      count += quantity;
      total += quantity * Number(input.dataset.price);
      if (quantity > 0) {
        labels.push(`${input.dataset.label} × ${quantity}`);
      }
    });
    saleForm.querySelector('[data-count]').textContent = count;
    saleForm.querySelector('[data-total]').textContent = `${money.format(total)} €`;
    saleForm.querySelector('[data-chosen]').textContent = labels.length ? labels.join('; ') : 'Още няма избрани места.';
    saleForm.querySelector('[data-over]').hidden = count <= limit;
    saleForm.querySelector('[type=submit]').disabled = count === 0 || count > limit;
  };
  saleForm.addEventListener('input', refresh);
  refresh();
}

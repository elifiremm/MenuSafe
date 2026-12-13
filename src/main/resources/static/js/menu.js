import {allergens, byId, categories, choices, diets, price, request, status} from './shared.js';

const filters = byId('filters');
const meals = byId('meals');
const detail = byId('detail');
const illustrations = new Map([
    ['Haydari', 'yogurt'], ['Mercimek Çorbası', 'soup'], ['Karides Güveç', 'shrimp']
]);
choices('categories', 'category', {'': 'Tümü', ...categories});
choices('diets', 'dietType', {'': 'Tümü', ...diets});
choices('exclusions', 'excludeAllergens', allergens, true);
byId('allergen-panel').open = !matchMedia('(max-width: 760px)').matches;

function mealView(meal) {
    const view = byId('meal-template').content.firstElementChild.cloneNode(true);
    const image = view.querySelector('img');
    const fallback = '/images/' + (illustrations.get(meal.name) || meal.category) + '.svg';
    image.alt = meal.name + ' için temsili görsel';
    image.addEventListener('error', () => image.src = fallback, {once: true});
    image.src = /^(https?:\/\/|\/(?!\/))/i.test(meal.imageUrl) ? meal.imageUrl : fallback;
    view.querySelector('small').textContent = categories[meal.category];
    view.querySelector('.diet').textContent = diets[meal.dietType];
    view.querySelector('h3').textContent = meal.name;
    view.querySelector('strong').textContent = price(meal);
    view.querySelector('.description').textContent = meal.description || 'Açıklama eklenmemiş.';
    view.querySelector('.ingredients').textContent = 'İçindekiler: ' + meal.ingredients;
    const allergy = view.querySelector('.allergens');
    const list = meal.allergens.map(key => allergens[key]).join(', ');
    allergy.textContent = meal.allergensKnown
        ? 'Alerjenler: ' + (list || 'Bildirilen yok')
        : 'Alerjen bilgisi bilinmiyor veya eksik.' + (list ? ' Bildirilen: ' + list : '');
    allergy.classList.toggle('unknown', !meal.allergensKnown);
    return view;
}

function card(meal) {
    const view = mealView(meal);
    const button = document.createElement('button');
    button.type = 'button';
    button.id = 'meal-' + meal.id;
    button.textContent = meal.name;
    button.setAttribute('aria-haspopup', 'dialog');
    button.onclick = () => {
        const content = mealView(meal);
        content.querySelector('h3').id = 'detail-name';
        byId('detail-body').replaceChildren(content);
        byId('detail-notice').textContent = meal.allergenNotice;
        detail.showModal();
    };
    view.querySelector('h3').replaceChildren(button);
    return view;
}

let pending;
let timer;
function refresh(delay = 0) {
    clearTimeout(timer);
    pending?.abort();
    pending = new AbortController();
    const signal = pending.signal;
    meals.replaceChildren();
    byId('count').textContent = '';
    status('Menü yükleniyor…');
    timer = setTimeout(async () => {
        const params = new URLSearchParams();
        for (const [key, value] of new FormData(filters)) {
            if (value.trim()) params.append(key, value.trim());
        }
        try {
            const result = await request('?' + params, {signal});
            if (signal.aborted) return;
            byId('count').textContent = result.length + ' yemek';
            status(result.length ? '' : 'Sonuç bulunamadı. Filtreleri değiştirmeyi deneyin.');
            if (result.length) byId('notice').textContent = result[0].allergenNotice;
            meals.replaceChildren(...result.map(card));
        } catch (error) {
            if (!signal.aborted) status(error.message, true);
        }
    }, delay);
}

filters.oninput = event => refresh(event.target.type === 'search' ? 250 : 0);
filters.onsubmit = event => {
    event.preventDefault();
    refresh();
};
filters.onreset = () => refresh();
byId('retry').onclick = () => refresh();
byId('close-detail').onclick = () => detail.close();
refresh();

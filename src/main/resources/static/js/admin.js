import {allergens, byId, categories, choices, diets, price, request, status} from './shared.js';

const editor = byId('editor');
const form = byId('meal-form');
const confirmation = byId('confirmation');
const rows = byId('rows');
let selectedId;

function populate(id, options) {
    byId(id).add(new Option('Seçiniz', ''));
    for (const [key, title] of Object.entries(options)) byId(id).add(new Option(title, key));
}

populate('category', categories);
populate('dietType', diets);
choices('allergens', 'allergens', allergens, true);

function edit(meal) {
    form.reset();
    selectedId = meal?.id;
    byId('form-title').textContent = meal ? 'Yemeği düzenle' : 'Yeni yemek';
    byId('form-error').textContent = '';
    if (meal) {
        for (const field of form.elements) {
            if (field.type === 'checkbox') field.checked = meal.allergens.includes(field.value);
            else if (field.name) field.value = meal[field.name] ?? '';
        }
    }
    editor.showModal();
}

function askDelete(meal) {
    selectedId = meal.id;
    byId('question').textContent = meal.name + ' silinsin mi?';
    byId('delete-error').textContent = '';
    confirmation.showModal();
}

function action(id, title, handler) {
    const button = document.createElement('button');
    button.id = id;
    button.textContent = title;
    button.onclick = handler;
    return button;
}

async function load() {
    rows.replaceChildren();
    byId('add').disabled = true;
    status('Yemekler yükleniyor…');
    try {
        const result = await request();
        for (const meal of result) {
            const row = rows.insertRow();
            row.id = 'row-' + meal.id;
            for (const value of [meal.name, categories[meal.category], diets[meal.dietType], price(meal)]) {
                row.insertCell().textContent = value;
            }
            row.insertCell().append(
                action('edit-' + meal.id, 'Düzenle', () => edit(meal)),
                action('delete-' + meal.id, 'Sil', () => askDelete(meal))
            );
        }
        status(result.length ? '' : 'Henüz yemek eklenmedi.');
    } catch (error) {
        status(error.message, true);
    } finally {
        byId('add').disabled = false;
    }
}

async function mutate(method, message, body) {
    const deleting = method === 'DELETE';
    const dialog = deleting ? confirmation : editor;
    const errorBox = byId(deleting ? 'delete-error' : 'form-error');
    const buttons = dialog.querySelectorAll('button');
    buttons.forEach(button => button.disabled = true);
    dialog.oncancel = event => event.preventDefault();
    errorBox.textContent = 'İşleniyor…';
    byId('feedback').textContent = '';
    try {
        await request(selectedId ? '/' + selectedId : '', {
            method,
            headers: {
                'Content-Type': 'application/json',
                [document.querySelector('meta[name="_csrf_header"]').content]:
                    document.querySelector('meta[name="_csrf"]').content
            },
            body: JSON.stringify(body)
        });
        dialog.close();
        byId('feedback').textContent = message;
        await load();
    } catch (error) {
        errorBox.textContent = error.message;
    } finally {
        buttons.forEach(button => button.disabled = false);
        dialog.oncancel = null;
    }
}

form.onsubmit = event => {
    event.preventDefault();
    const data = new FormData(form);
    const meal = Object.fromEntries(data);
    if (!meal.name.trim() || !meal.ingredients.trim() || !meal.category || !meal.dietType) {
        byId('form-error').textContent = 'Yemek adı, içindekiler, kategori ve beslenme türü zorunludur.';
        return;
    }
    if (!byId('price').validity.valid) {
        byId('form-error').textContent = 'Sıfır veya üzerinde, en fazla iki ondalık basamaklı bir fiyat girin.';
        return;
    }
    meal.price = Number(meal.price);
    meal.allergensKnown = meal.allergensKnown === 'true';
    meal.allergens = data.getAll('allergens');
    mutate(selectedId ? 'PUT' : 'POST', selectedId ? 'Yemek güncellendi.' : 'Yemek eklendi.', meal);
};

byId('add').onclick = () => edit();
byId('retry').onclick = load;
byId('cancel').onclick = () => editor.close();
byId('keep').onclick = () => confirmation.close();
byId('confirm-delete').onclick = () => mutate('DELETE', 'Yemek silindi.');
load();

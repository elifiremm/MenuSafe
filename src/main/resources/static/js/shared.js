export const byId = id => document.getElementById(id);
export const categories = {
    STARTER: 'Başlangıç', MAIN_COURSE: 'Ana yemek', SALAD: 'Salata',
    DESSERT: 'Tatlı', BEVERAGE: 'İçecek'
};
export const diets = {NORMAL: 'Normal', VEGETARIAN: 'Vejetaryen', VEGAN: 'Vegan'};
export const allergens = {
    GLUTEN: 'Gluten', MILK: 'Süt', EGG: 'Yumurta', PEANUTS: 'Yer fıstığı',
    TREE_NUTS: 'Sert kabuklu yemişler', SOY: 'Soya', FISH: 'Balık',
    CRUSTACEANS: 'Kabuklu deniz ürünleri', SESAME: 'Susam', CELERY: 'Kereviz',
    MUSTARD: 'Hardal', LUPIN: 'Acı bakla', MOLLUSCS: 'Yumuşakçalar', SULPHITES: 'Sülfitler'
};
const currency = new Intl.NumberFormat('tr-TR', {style: 'currency', currency: 'TRY'});
export const price = meal => currency.format(meal.price);

export function choices(container, name, options, multiple = false) {
    for (const [value, title] of Object.entries(options)) {
        const label = document.createElement('label');
        const input = document.createElement('input');
        input.type = multiple ? 'checkbox' : 'radio';
        input.name = name;
        input.value = value;
        input.id = name + '-' + (value || 'all');
        input.defaultChecked = value === '';
        label.append(input, title);
        byId(container).append(label);
    }
}

export async function request(path = '', options = {}) {
    let response;
    try {
        response = await fetch('/api/meals' + path, options);
    } catch (error) {
        if (error.name === 'AbortError') throw error;
        throw new Error('Sunucuya ulaşılamadı. Bağlantınızı kontrol edin.');
    }
    if (response.status === 204) return;
    const data = await response.json().catch(() => null);
    if (!response.ok || !data) {
        throw new Error([data?.message || 'İstek tamamlanamadı.', ...(data?.errors || [])].join(' '));
    }
    return data;
}

export function status(message, failed = false) {
    byId('status').textContent = message;
    byId('status').classList.toggle('error', failed);
    byId('retry').hidden = !failed;
}

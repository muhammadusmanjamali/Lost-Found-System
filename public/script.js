
// Short way to get an element by its id
const $ = id => document.getElementById(id);
const form = $('itemForm');
// True when we are editing an item
let editing = false;

// Sends a request to the server and shows errors
async function request(url, options) {
try {
const res = await fetch(url, options);
const data = await res.json();
if (!res.ok) throw new Error(data.message);
return data;
} catch (err) {
$('message').textContent = err instanceof TypeError ? 'Server is not running. Start Main.java.' : err.message;
return null;
}
}

// Creates a new element and adds it to the page
function add(parent, tag, text) {
const el = document.createElement(tag);
el.textContent = text;
parent.appendChild(el);
return el;
}

// Shows the items as cards
function show(items) {
$('list').replaceChildren();
if (!items.length) add($('list'), 'p', 'No items yet. Add one using the form.');
for (const item of items) {
const card = add($('list'), 'article', '');
card.className = 'tag ' + item.status;
add(card, 'h3', `${item.name} (${item.status})`);
add(card, 'p', `ID: ${item.id}, Location: ${item.location}`);
add(card, 'p', item.description);
add(card, 'button', 'Edit').onclick = () => startEdit(item);
const del = add(card, 'button', 'Delete');
del.className = 'plain';
del.onclick = () => remove(item.id);
}
}

// Gets all items from the server
async function load() {
const items = await request('/api/items');
if (items) show(items);
}

// Clears the form and goes back to add mode
function reset() {
editing = false;
form.reset();
form.elements.id.readOnly = false;
$('formTitle').textContent = $('saveBtn').textContent = 'Add item';
$('cancelBtn').hidden = true;
}

// Fills the form with the item we want to edit
function startEdit(item) {
editing = true;
for (const key in item) form.elements[key].value = item[key];
form.elements.id.readOnly = true;
$('formTitle').textContent = $('saveBtn').textContent = 'Save changes';
$('cancelBtn').hidden = false;
form.scrollIntoView();
}

// Asks first, then deletes the item
async function remove(id) {
if (!confirm(`Delete item ${id}?`)) return;
const data = await request('/api/items?id=' + id, { method: 'DELETE' });
if (!data) return;
reset();
$('message').textContent = data.message;
load();
}

// Add or update an item when the form is submitted
form.onsubmit = async e => {
e.preventDefault();
const data = await request('/api/items', {
method: editing ? 'PUT' : 'POST',
body: new URLSearchParams(new FormData(form))
});
if (!data) return;
reset();
$('message').textContent = data.message;
load();
};

// Search an item by its ID
$('searchForm').onsubmit = async e => {
e.preventDefault();
$('message').textContent = '';
const items = await request('/api/items?id=' + $('searchId').value);
show(items || []);
if (!items) $('list').replaceChildren();
};

// Cancel and Show All buttons
$('cancelBtn').onclick = reset;
$('allBtn').onclick = () => { $('message').textContent = ''; load(); };
load();

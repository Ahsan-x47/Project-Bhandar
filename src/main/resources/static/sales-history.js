Object.assign(text.en, {
    salesHistory: 'Sales history',
    mySales: 'My sales',
    recentSales: 'Recent sales',
    viewAll: 'View all',
    invoice: 'Invoice',
    dateTime: 'Date & time',
    cashier: 'Cashier',
    customer: 'Customer',
    fromDate: 'From',
    toDate: 'To',
    applyFilters: 'Apply',
    searchSales: 'Search invoice, customer, or cashier',
    searchOwnSales: 'Search invoice or customer',
    noSales: 'No sales found for these filters.',
    loading: 'Loading...',
    showing: 'Showing',
    of: 'of',
    previous: 'Previous',
    next: 'Next',
    page: 'Page'
});
Object.assign(text.bn, {
    salesHistory: 'বিক্রয় ইতিহাস',
    mySales: 'আমার বিক্রয়',
    recentSales: 'সাম্প্রতিক বিক্রয়',
    viewAll: 'সব দেখুন',
    invoice: 'ইনভয়েস',
    dateTime: 'তারিখ ও সময়',
    cashier: 'ক্যাশিয়ার',
    customer: 'গ্রাহক',
    fromDate: 'শুরু',
    toDate: 'শেষ',
    applyFilters: 'প্রয়োগ করুন',
    searchSales: 'ইনভয়েস, গ্রাহক বা ক্যাশিয়ার খুঁজুন',
    searchOwnSales: 'ইনভয়েস বা গ্রাহক খুঁজুন',
    noSales: 'এই ফিল্টারে কোনো বিক্রয় নেই।',
    loading: 'লোড হচ্ছে...',
    showing: 'দেখানো হচ্ছে',
    of: 'এর মধ্যে',
    previous: 'আগের',
    next: 'পরের',
    page: 'পৃষ্ঠা'
});

const salesHistoryState = {
    from: dateBefore(29),
    to: today(),
    search: '',
    page: 0,
    size: 25
};
let salesHistoryRequest = 0;

function salesHistoryDate(value) {
    const date = new Date(value);
    return Number.isNaN(date.getTime()) ? '' : date.toLocaleString(state.lang === 'bn' ? 'bn-BD' : 'en-US');
}

function salesTableRows(sales, includeDetails = false) {
    if (!sales.length) return `<p class="empty">${t('noSales')}</p>`;
    const includeCashier = includeDetails && state.user?.role !== 'CASHIER';
    return `<div class="table-wrap"><table><thead><tr><th>${t('invoice')}</th><th>${t('dateTime')}</th>${includeCashier ? `<th>${t('cashier')}</th>` : ''}${includeDetails ? `<th>${t('customer')}</th>` : ''}<th>${t('total')}</th><th>${t('payment')}</th></tr></thead><tbody>${sales.map(sale => `<tr><td>${esc(sale.invoice_number)}</td><td>${esc(salesHistoryDate(sale.created_at))}</td>${includeCashier ? `<td>${esc(sale.cashier_name)}</td>` : ''}${includeDetails ? `<td>${esc(sale.customer_name || '—')}</td>` : ''}<td>${money(sale.total_amount)}</td><td>${esc(sale.payment_method)}</td></tr>`).join('')}</tbody></table></div>`;
}

const dashboardWithoutRecentSales = dashboard;
dashboard = async () => {
    const dashboardUser = state.user;
    await dashboardWithoutRecentSales();
    if (state.view !== 'dashboard' || !dashboardUser || state.user !== dashboardUser || dashboardUser.role === 'CASHIER') return;

    $('#content').insertAdjacentHTML('beforeend', `
        <section class="card" style="margin-top:16px">
            <div class="section-title">
                <h3>${t('recentSales')}</h3>
                <button class="button secondary" data-view="salesHistory">${t('viewAll')}</button>
            </div>
            <div id="dashboard-recent-sales"><p class="muted">${t('loading')}</p></div>
        </section>`);

    try {
        const sales = await api('/reports/recent-sales?limit=5');
        if (state.view === 'dashboard' && state.user === dashboardUser) {
            const results = $('#dashboard-recent-sales');
            if (results) results.innerHTML = salesTableRows(sales);
        }
    } catch (error) {
        const results = $('#dashboard-recent-sales');
        if (results && state.view === 'dashboard' && state.user === dashboardUser) {
            results.innerHTML = `<p class="error">${esc(error.message)}</p>`;
        }
    }
};

async function loadSalesHistory(page = 0) {
    const requestId = ++salesHistoryRequest;
    const requestUser = state.user;
    const results = $('#sales-history-results');
    const pagination = $('#sales-history-pagination');
    results.innerHTML = `<p class="muted">${t('loading')}</p>`;
    pagination.textContent = '';

    const params = new URLSearchParams({
        from: salesHistoryState.from,
        to: salesHistoryState.to,
        search: salesHistoryState.search,
        page: String(page),
        size: String(salesHistoryState.size)
    });

    try {
        const result = await api(`/reports/sales-history?${params}`);
        if (requestId !== salesHistoryRequest || state.view !== 'salesHistory' || state.user !== requestUser) return;

        salesHistoryState.page = result.page;
        results.innerHTML = salesTableRows(result.items, true);
        const pages = Math.ceil(result.total / result.size);
        const first = result.total === 0 ? 0 : result.page * result.size + 1;
        const last = Math.min((result.page + 1) * result.size, result.total);
        pagination.innerHTML = `
            <span class="muted">${t('showing')} ${first}-${last} ${t('of')} ${result.total}</span>
            <span class="muted">${t('page')} ${result.total === 0 ? 0 : result.page + 1} ${t('of')} ${pages}</span>
            <button id="sales-history-previous" class="button secondary" type="button" ${result.page === 0 ? 'disabled' : ''}>${t('previous')}</button>
            <button id="sales-history-next" class="button secondary" type="button" ${result.page + 1 >= pages ? 'disabled' : ''}>${t('next')}</button>`;
        $('#sales-history-previous').onclick = () => loadSalesHistory(result.page - 1);
        $('#sales-history-next').onclick = () => loadSalesHistory(result.page + 1);
    } catch (error) {
        if (requestId !== salesHistoryRequest || state.view !== 'salesHistory' || state.user !== requestUser) return;
        results.innerHTML = `<p class="error">${esc(error.message)}</p>`;
    }
}

async function salesHistory() {
    if (!state.user) {
        state.view = 'dashboard';
        return renderWithoutSalesHistory();
    }

    const cashierView = state.user.role === 'CASHIER';
    const searchLabel = t(cashierView ? 'searchOwnSales' : 'searchSales');
    layout(t(cashierView ? 'mySales' : 'salesHistory'), `
        <section class="card">
            <form id="sales-history-filters" class="toolbar">
                <label class="field">${t('fromDate')}<input id="sales-history-from" type="date" required></label>
                <label class="field">${t('toDate')}<input id="sales-history-to" type="date" required></label>
                <label class="field sales-history-search">${searchLabel}<input id="sales-history-search" type="search" maxlength="100" placeholder="${searchLabel}"></label>
                <button class="button primary" type="submit">${t('applyFilters')}</button>
            </form>
            <div id="sales-history-results" aria-live="polite"></div>
            <div id="sales-history-pagination" class="actions sales-history-pagination"></div>
        </section>`);

    $('#sales-history-from').value = salesHistoryState.from;
    $('#sales-history-to').value = salesHistoryState.to;
    $('#sales-history-search').value = salesHistoryState.search;
    $('#sales-history-filters').onsubmit = event => {
        event.preventDefault();
        salesHistoryState.from = $('#sales-history-from').value;
        salesHistoryState.to = $('#sales-history-to').value;
        salesHistoryState.search = $('#sales-history-search').value.trim();
        loadSalesHistory(0);
    };
    await loadSalesHistory(salesHistoryState.page);
}

const renderWithoutSalesHistory = render;
render = async () => {
    if (state.view === 'salesHistory') return salesHistory();
    return renderWithoutSalesHistory();
};

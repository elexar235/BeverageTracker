const API_URL = '';

let beverageCatalog = [];
let cachedUsers = [];

const RULE_META = {
    TOTAL_DRINKS: { icon: '🥤', label: 'Total Drinks', unit: 'drinks', defaultTarget: 10 },
    TOTAL_VOLUME_ML: { icon: '🫗', label: 'Physical Volume', unit: 'ml', defaultTarget: 3000 },
    EFFECTIVE_HYDRATION_ML: { icon: '💧', label: 'Scored Hydration', unit: 'ml', defaultTarget: 5000 },
    DAILY_STREAK: { icon: '🔥', label: 'Daily Streak', unit: 'days', defaultTarget: 3 },
    WATER_PERCENTAGE: { icon: '🚰', label: 'Pure Water Share', unit: '%', defaultTarget: 80 }
};

document.addEventListener('DOMContentLoaded', () => {
    renderAuthStatus();
    loadBeverageTypes();
    loadUsers();
    loadLeaderboard();
    loadAdminRules();

    document.getElementById('amount').addEventListener('input', updateEffectivePreview);
    document.getElementById('beverageTypeId').addEventListener('change', updateEffectivePreview);
    document.getElementById('userId').addEventListener('change', () => loadAchievements());
    document.getElementById('achRuleType').addEventListener('change', updateRuleTargetHint);
    updateRuleTargetHint();
});

function getAuthSession() {
    const raw = localStorage.getItem('bt_auth');
    if (!raw) return null;
    try {
        return JSON.parse(raw);
    } catch {
        return null;
    }
}

function setAuthSession(authData) {
    localStorage.setItem('bt_auth', JSON.stringify(authData));
    renderAuthStatus();
    loadUsers();
    loadAdminRules();
}

function logout() {
    localStorage.removeItem('bt_auth');
    renderAuthStatus();
    loadAdminRules();
}

function getAuthHeaders() {
    const session = getAuthSession();
    const headers = { 'Content-Type': 'application/json' };
    if (session && session.token) {
        headers['Authorization'] = `Bearer ${session.token}`;
    }
    return headers;
}

function renderAuthStatus() {
    const box = document.getElementById('authStatusBox');
    const session = getAuthSession();

    if (session && session.token) {
        const isAdmin = session.role === 'ROLE_ADMIN';
        const matchedUser = cachedUsers.find(u => u.id === session.userId);
        const streakDays = matchedUser ? (matchedUser.currentStreakDays || 0) : 0;
        box.innerHTML = `
            <div class="logged-in-pill">
                <span>👤 <strong>${session.username}</strong></span>
                <span class="role-badge ${isAdmin ? 'admin' : 'user'}">${session.role}</span>
                <span class="goal-tag">🎯 ${session.dailyWaterGoalMl || 2000} ml</span>
                <span class="streak-pill">🔥 ${streakDays}d</span>
                <button onclick="logout()" class="btn-secondary btn-sm">Sign Out</button>
            </div>
        `;
    } else {
        box.innerHTML = `
            <div class="logged-out-pill">
                <span>🔓 Guest Mode (Sign in for JWT / Admin actions)</span>
            </div>
        `;
    }
}

function updateRuleTargetHint() {
    const ruleType = document.getElementById('achRuleType').value;
    const meta = RULE_META[ruleType] || RULE_META.TOTAL_DRINKS;
    const label = document.getElementById('achTargetLabel');
    const input = document.getElementById('achTargetValue');
    label.textContent = `Target Value (${meta.unit})`;
    input.max = ruleType === 'WATER_PERCENTAGE' ? '100' : '';
    input.placeholder = `e.g. ${meta.defaultTarget}`;
}

function formatRuleCondition(ruleType, targetValue) {
    const meta = RULE_META[ruleType] || RULE_META.TOTAL_DRINKS;
    return `${meta.icon} ${meta.label}: ${targetValue} ${meta.unit}`;
}

// --- AUTHENTICATION ---
document.getElementById('loginForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        username: document.getElementById('loginUsername').value.trim(),
        password: document.getElementById('loginPassword').value
    };

    try {
        const res = await fetch(`${API_URL}/api/auth/login`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        if (res.ok) {
            const authData = await res.json();
            setAuthSession(authData);
            document.getElementById('loginForm').reset();
        } else {
            const msg = await res.text();
            alert(msg || 'Invalid credentials');
        }
    } catch (err) {
        console.error(err);
        alert('Login request failed');
    }
});

async function quickAdminLogin() {
    document.getElementById('loginUsername').value = 'admin';
    document.getElementById('loginPassword').value = 'admin123';
    document.getElementById('loginForm').requestSubmit();
}

document.getElementById('registerForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        username: document.getElementById('regUsername').value.trim(),
        email: document.getElementById('regEmail').value.trim(),
        password: document.getElementById('regPassword').value,
        dailyWaterGoalMl: parseInt(document.getElementById('regGoal').value, 10) || 2000
    };

    try {
        const res = await fetch(`${API_URL}/api/auth/register`, {
            method: 'POST',
            headers: { 'Content-Type': 'application/json' },
            body: JSON.stringify(payload)
        });
        if (res.ok) {
            const authData = await res.json();
            setAuthSession(authData);
            document.getElementById('registerForm').reset();
        } else {
            const msg = await res.text();
            alert(msg || 'Registration failed');
        }
    } catch (err) {
        console.error(err);
        alert('Registration request failed');
    }
});

// --- BEVERAGE TYPES ---
async function loadBeverageTypes() {
    const select = document.getElementById('beverageTypeId');
    const catalogList = document.getElementById('beverageTypesList');

    try {
        const res = await fetch(`${API_URL}/beverage-types`);
        beverageCatalog = await res.json();

        select.innerHTML = beverageCatalog.map(b => `
            <option value="${b.id}" data-factor="${b.hydrationFactor}">
                ${b.icon || '🥤'} ${b.name} (${b.hydrationFactor}x)
            </option>
        `).join('');

        catalogList.innerHTML = beverageCatalog.map(b => `
            <div class="beverage-chip">
                <span class="bev-icon">${b.icon || '🥤'}</span>
                <div class="bev-info">
                    <strong>${b.name}</strong>
                    <small>Scoring coefficient: ${Number(b.hydrationFactor).toFixed(2)}</small>
                </div>
            </div>
        `).join('');

        updateEffectivePreview();
    } catch (err) {
        console.error(err);
        catalogList.innerHTML = '<p class="error">Failed to load beverage types</p>';
    }
}

function setAmount(ml) {
    document.getElementById('amount').value = ml;
    updateEffectivePreview();
}

function updateEffectivePreview() {
    const amount = parseInt(document.getElementById('amount').value, 10) || 0;
    const select = document.getElementById('beverageTypeId');
    const selectedOpt = select.options[select.selectedIndex];
    const factor = selectedOpt ? parseFloat(selectedOpt.getAttribute('data-factor') || '1.0') : 1.0;
    const effective = Math.round(amount * factor);
    document.getElementById('effectivePreview').textContent = `Scored volume: ${effective} ml`;
}

// --- LOG CONSUMPTION ---
document.getElementById('addConsumptionForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const selectedUserId = parseInt(document.getElementById('userId').value, 10);
    const data = {
        userId: selectedUserId,
        beverageTypeId: parseInt(document.getElementById('beverageTypeId').value, 10),
        amountMl: parseInt(document.getElementById('amount').value, 10)
    };

    try {
        const response = await fetch(`${API_URL}/consumptions`, {
            method: 'POST',
            headers: getAuthHeaders(),
            body: JSON.stringify(data)
        });
        if (response.ok) {
            const logged = await response.json();
            alert(`Logged ${logged.amountMl} ml of ${logged.beverageName} (Scored volume: ${logged.effectiveHydrationMl} ml) 💧`);
            await loadUsers(selectedUserId);
            loadLeaderboard();
            loadAchievements(selectedUserId);
        } else {
            const errorMsg = await response.text();
            alert(errorMsg || 'Error logging beverage');
        }
    } catch (err) {
        console.error(err);
    }
});

// --- ADMIN: CREATE BEVERAGE TYPE ---
document.getElementById('addBeverageForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const payload = {
        name: document.getElementById('bevName').value.trim(),
        hydrationFactor: parseFloat(document.getElementById('bevFactor').value),
        icon: document.getElementById('bevIcon').value.trim() || '🥤'
    };

    try {
        const res = await fetch(`${API_URL}/beverage-types`, {
            method: 'POST',
            headers: getAuthHeaders(),
            body: JSON.stringify(payload)
        });
        if (res.ok) {
            document.getElementById('addBeverageForm').reset();
            loadBeverageTypes();
        } else if (res.status === 401 || res.status === 403) {
            alert('Access Denied (403): Please sign in as Admin (ROLE_ADMIN) first!');
        } else {
            const msg = await res.text();
            alert(msg || 'Failed to create beverage type');
        }
    } catch (err) {
        console.error(err);
    }
});

// --- ADMIN: CREATE DYNAMIC ACHIEVEMENT RULE ---
document.getElementById('addAchievementForm').addEventListener('submit', async (e) => {
    e.preventDefault();
    const ruleType = document.getElementById('achRuleType').value;
    const targetValue = parseInt(document.getElementById('achTargetValue').value, 10);

    const payload = {
        name: document.getElementById('achName').value.trim(),
        description: document.getElementById('achDesc').value.trim(),
        points: parseInt(document.getElementById('achPoints').value, 10),
        ruleType: ruleType,
        targetValue: targetValue,
        active: true
    };

    try {
        const res = await fetch(`${API_URL}/api/admin/achievements`, {
            method: 'POST',
            headers: getAuthHeaders(),
            body: JSON.stringify(payload)
        });
        if (res.ok) {
            document.getElementById('addAchievementForm').reset();
            updateRuleTargetHint();
            loadAdminRules();
            loadAchievements();
        } else if (res.status === 401 || res.status === 403) {
            alert('Access Denied (403): Please sign in as Admin (ROLE_ADMIN) first!');
        } else {
            const msg = await res.text();
            alert(msg || 'Failed to create achievement rule');
        }
    } catch (err) {
        console.error(err);
    }
});

// --- ADMIN: LIST, TOGGLE & DELETE RULES ---
async function loadAdminRules() {
    const tbody = document.querySelector('#adminRulesTable tbody');
    if (!tbody) return;

    try {
        const res = await fetch(`${API_URL}/achievements`);
        const rules = await res.json();

        if (!rules.length) {
            tbody.innerHTML = '<tr><td colspan="6">No rules configured yet.</td></tr>';
            return;
        }

        tbody.innerHTML = rules.map(r => {
            const meta = RULE_META[r.ruleType] || RULE_META.TOTAL_DRINKS;
            const active = r.active !== false;
            return `
                <tr class="${active ? '' : 'row-muted'}">
                    <td>
                        <strong>${r.name}</strong><br>
                        <small style="color: var(--text-secondary);">${r.description || ''}</small>
                    </td>
                    <td><span class="rule-tag">${meta.icon} ${r.ruleType}</span></td>
                    <td><strong>${r.targetValue} ${meta.unit}</strong></td>
                    <td>⭐ ${r.points || 0}</td>
                    <td>
                        <span class="status-pill ${active ? 'active' : 'inactive'}">
                            ${active ? 'ACTIVE' : 'PAUSED'}
                        </span>
                    </td>
                    <td>
                        <div class="action-btns">
                            <button onclick="toggleRule(${r.id})" class="btn-secondary btn-sm">${active ? 'Pause' : 'Enable'}</button>
                            <button onclick="deleteRule(${r.id})" class="btn-danger btn-sm" style="margin-top:0;">Delete</button>
                        </div>
                    </td>
                </tr>
            `;
        }).join('');
    } catch (err) {
        console.error(err);
        tbody.innerHTML = '<tr><td colspan="6">Failed to load rules</td></tr>';
    }
}

async function toggleRule(id) {
    try {
        const res = await fetch(`${API_URL}/api/admin/achievements/${id}/toggle`, {
            method: 'PATCH',
            headers: getAuthHeaders()
        });
        if (res.ok) {
            loadAdminRules();
            loadAchievements();
        } else if (res.status === 401 || res.status === 403) {
            alert('Access Denied (403): Sign in as Admin (ROLE_ADMIN) to toggle rules.');
        } else {
            alert(await res.text() || 'Failed to toggle rule');
        }
    } catch (err) {
        console.error(err);
    }
}

async function deleteRule(id) {
    if (!confirm('Delete this achievement rule?')) return;
    try {
        const res = await fetch(`${API_URL}/api/admin/achievements/${id}`, {
            method: 'DELETE',
            headers: getAuthHeaders()
        });
        if (res.ok) {
            loadAdminRules();
            loadAchievements();
            loadUsers();
        } else if (res.status === 401 || res.status === 403) {
            alert('Access Denied (403): Sign in as Admin (ROLE_ADMIN) to delete rules.');
        } else {
            alert(await res.text() || 'Failed to delete rule');
        }
    } catch (err) {
        console.error(err);
    }
}

// --- ACHIEVEMENTS PROGRESS TRACKER ---
async function loadAchievements(forcedUserId) {
    const list = document.getElementById('achievementsList');
    const subtitle = document.getElementById('achievementProgressSubtitle');
    const userSelect = document.getElementById('userId');
    const selectedUserId = forcedUserId || (userSelect && userSelect.value ? parseInt(userSelect.value, 10) : null);

    list.innerHTML = '<p>Loading...</p>';

    try {
        if (selectedUserId) {
            const res = await fetch(`${API_URL}/achievements/progress/${selectedUserId}`);
            if (res.ok) {
                const items = await res.json();
                const user = cachedUsers.find(u => u.id === selectedUserId);
                if (user) {
                    subtitle.innerHTML = `Tracking live progress for <strong>${user.username}</strong> — Current Streak: <span class="streak-inline">🔥 ${user.currentStreakDays || 0} days</span> (Best: ${user.longestStreakDays || 0} days)`;
                }

                if (!items.length) {
                    list.innerHTML = '<p>No active achievement rules defined yet.</p>';
                    return;
                }

                list.innerHTML = items.map(a => {
                    const meta = RULE_META[a.ruleType] || RULE_META.TOTAL_DRINKS;
                    return `
                        <div class="achievement-card ${a.unlocked ? 'unlocked' : 'locked'}">
                            <div class="ach-card-top">
                                <span class="rule-tag">${formatRuleCondition(a.ruleType, a.targetValue)}</span>
                                <span class="unlock-pill ${a.unlocked ? 'done' : 'pending'}">
                                    ${a.unlocked ? '✅ Unlocked' : '🔒 Locked'}
                                </span>
                            </div>
                            <h3>${a.unlocked ? '🏅' : '🎯'} ${a.name}</h3>
                            <p>${a.description || 'No description'}</p>
                            <div class="progress-track">
                                <div class="progress-fill ${a.unlocked ? 'done' : ''}" style="width: ${a.progressPercent}%;"></div>
                            </div>
                            <div class="ach-card-bottom">
                                <span>${a.currentValue} / ${a.targetValue} ${meta.unit} (${a.progressPercent}%)</span>
                                <span class="points-tag">⭐ ${a.points || 0} pts</span>
                            </div>
                        </div>
                    `;
                }).join('');
                return;
            }
        }

        // Fallback if no user exists yet
        const res = await fetch(`${API_URL}/achievements`);
        const achievements = await res.json();
        if (!achievements.length) {
            list.innerHTML = '<p>No achievements defined yet.</p>';
            return;
        }
        list.innerHTML = achievements.map(a => `
            <div class="achievement-card locked">
                <div class="ach-card-top">
                    <span class="rule-tag">${formatRuleCondition(a.ruleType, a.targetValue)}</span>
                </div>
                <h3>🏅 ${a.name}</h3>
                <p>${a.description || 'No description'}</p>
                <div class="ach-card-bottom">
                    <span class="points-tag">⭐ ${a.points || 0} pts</span>
                </div>
            </div>
        `).join('');
    } catch (err) {
        console.error(err);
        list.innerHTML = '<p class="error">Failed to load achievements</p>';
    }
}

// --- USERS LIST ---
async function loadUsers(preferredUserId) {
    const list = document.getElementById('usersList');
    const userSelect = document.getElementById('userId');
    list.innerHTML = '<p>Loading...</p>';

    try {
        const res = await fetch(`${API_URL}/users`);
        const users = await res.json();
        cachedUsers = users;
        const session = getAuthSession();
        const targetId = preferredUserId || (session ? session.userId : (users[0] ? users[0].id : null));

        userSelect.innerHTML = users.map(u => `
            <option value="${u.id}" ${targetId === u.id ? 'selected' : ''}>
                #${u.id} — ${u.username} (Goal: ${u.dailyWaterGoalMl || 2000} ml | 🔥 ${u.currentStreakDays || 0}d)
            </option>
        `).join('');

        renderAuthStatus();
        loadAchievements(targetId);

        list.innerHTML = users.map(user => `
            <div class="user-item">
                <div style="display:flex; justify-content:space-between; align-items:center;">
                    <span class="id-badge">ID: ${user.id}</span>
                    <span class="role-badge ${user.role === 'ROLE_ADMIN' ? 'admin' : 'user'}">${user.role || 'ROLE_USER'}</span>
                </div>
                <h3>${user.username}</h3>
                <p>${user.email}</p>
                <p style="margin-top:0.35rem; color:#38bdf8; font-weight:600;">🎯 Goal: ${user.dailyWaterGoalMl || 2000} ml/day</p>
                <div class="streak-box">
                    🔥 Streak: <strong>${user.currentStreakDays || 0}d</strong>
                    <span style="color: var(--text-secondary);">| Best: ${user.longestStreakDays || 0}d</span>
                </div>

                <div class="achievements" style="margin-top:0.5rem;">
                    ${(user.achievements || []).map(ach => `<span class="achievement-badge">🏅 ${ach}</span>`).join('')}
                </div>

                <button onclick="deleteUser(${user.id})" class="btn-danger">Delete 🗑️</button>
            </div>
        `).join('');
    } catch (err) {
        list.innerHTML = '<p class="error">Failed to load users</p>';
    }
}

async function deleteUser(id) {
    if (!confirm('Are you sure you want to delete this user?')) return;

    try {
        const response = await fetch(`${API_URL}/users/${id}`, {
            method: 'DELETE',
            headers: getAuthHeaders()
        });
        if (response.ok) {
            loadUsers();
            loadLeaderboard();
        } else {
            alert('Failed to delete user');
        }
    } catch (err) {
        console.error(err);
    }
}

// --- LEADERBOARD ---
async function loadLeaderboard() {
    const tbody = document.querySelector('#leaderboardTable tbody');
    tbody.innerHTML = '<tr><td colspan="3">Loading...</td></tr>';

    try {
        const res = await fetch(`${API_URL}/consumptions/stats/leaderboard`);
        const stats = await res.json();

        if (stats.length === 0) {
            tbody.innerHTML = '<tr><td colspan="3">No beverage entries logged yet. Be the first!</td></tr>';
            return;
        }

        tbody.innerHTML = stats.map((stat, index) => `
            <tr>
                <td>#${index + 1}${index === 0 ? ' 👑' : ''}</td>
                <td><strong>${stat.username}</strong></td>
                <td>${(stat.totalAmountMl / 1000).toFixed(2)} L (${stat.totalAmountMl} ml)</td>
            </tr>
        `).join('');
    } catch (err) {
        tbody.innerHTML = '<tr><td colspan="3">Failed to load leaderboard</td></tr>';
    }
}

(function () {
    const STATUS = {
        0: {text: '草稿', cls: 'status-draft'},
        1: {text: '待审核', cls: 'status-pending'},
        2: {text: '已发布', cls: 'status-published'},
        3: {text: '已驳回', cls: 'status-rejected'},
        4: {text: '已下架', cls: 'status-offline'}
    };

    function escapeHtml(value) {
        if (value === null || value === undefined) return '';
        return String(value).replace(/[&<>"']/g, function (ch) {
            return {'&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;'}[ch];
        });
    }

    function toast(message, type) {
        let box = document.getElementById('toast-box');
        if (!box) {
            box = document.createElement('div');
            box.id = 'toast-box';
            document.body.appendChild(box);
        }
        const item = document.createElement('div');
        item.className = 'toast ' + (type || 'info');
        item.textContent = message;
        box.appendChild(item);
        setTimeout(function () { item.classList.add('show'); }, 10);
        setTimeout(function () {
            item.classList.remove('show');
            setTimeout(function () { item.remove(); }, 300);
        }, 3000);
    }

    function formatDateTime(value) {
        if (!value) return '—';
        return String(value).replace('T', ' ').replace(/\.\d+$/, '').substring(0, 19);
    }

    function statusBadge(status) {
        const item = STATUS[status] || {text: '未知', cls: 'status-draft'};
        return '<span class="badge ' + item.cls + '">' + item.text + '</span>';
    }

    function hasPerm(code) {
        const user = window.CMS_UI.user;
        if (!user || !user.permissions) return false;
        return user.permissions.indexOf('*:*:*') >= 0 || user.permissions.indexOf(code) >= 0;
    }

    function hasRole(code) {
        const user = window.CMS_UI.user;
        return !!(user && user.roles && user.roles.indexOf(code) >= 0);
    }

    function isAdmin() {
        return hasRole('SUPER_ADMIN') || hasPerm('*:*:*');
    }

    function isEditor() { return hasRole('EDITOR'); }
    function isAuditor() { return hasRole('AUDITOR'); }
    function isAuthorOnly() {
        return hasRole('AUTHOR') && !isAdmin() && !isEditor() && !isAuditor();
    }

    function applyPermissions() {
        document.querySelectorAll('[data-perm]').forEach(function (el) {
            if (!hasPerm(el.getAttribute('data-perm'))) {
                el.style.display = 'none';
            }
        });
    }

    function requirePerm(code) {
        if (hasPerm(code)) {
            return true;
        }
        try {
            sessionStorage.setItem('cms_flash', '无权限访问该页面');
        } catch (e) {
            // ignore
        }
        window.location.replace('index.html');
        return false;
    }

    function stripHtml(html) {
        if (!html) return '';
        return String(html).replace(/<[^>]+>/g, ' ')
            .replace(/&nbsp;/g, ' ').replace(/&lt;/g, '<').replace(/&gt;/g, '>')
            .replace(/&amp;/g, '&').replace(/\s+/g, ' ').trim();
    }

    function sanitizeHtml(html) {
        if (!html) return '';
        const doc = new DOMParser().parseFromString('<div id="__root">' + html + '</div>', 'text/html');
        const root = doc.getElementById('__root');
        if (!root) return '';
        const allowed = new Set(['P', 'BR', 'STRONG', 'B', 'EM', 'I', 'U', 'H1', 'H2', 'H3', 'H4',
            'UL', 'OL', 'LI', 'BLOCKQUOTE', 'A', 'IMG', 'SPAN', 'DIV', 'CODE', 'PRE']);
        Array.from(root.querySelectorAll('*')).forEach(function (el) {
            if (!allowed.has(el.tagName)) {
                el.remove();
                return;
            }
            Array.from(el.attributes).forEach(function (attr) {
                const name = attr.name.toLowerCase();
                const value = attr.value || '';
                if (name.indexOf('on') === 0 || name === 'style' || name === 'class') {
                    el.removeAttribute(attr.name);
                } else if ((name === 'href' || name === 'src') && /^\s*javascript:/i.test(value)) {
                    el.removeAttribute(attr.name);
                }
            });
        });
        return root.innerHTML;
    }

    async function initShell(active) {
        try {
            const user = await CMS_API.get('/auth/me');
            window.CMS_UI.user = user;
            const nameEl = document.getElementById('userName');
            if (nameEl) nameEl.textContent = user.nickname || user.username;
            const roleEl = document.getElementById('userRole');
            if (roleEl) {
                const labels = {
                    SUPER_ADMIN: '超级管理员',
                    EDITOR: '内容编辑',
                    AUDITOR: '审核员',
                    AUTHOR: '作者'
                };
                const roleText = (user.roles || []).map(function (role) {
                    return labels[role] || role;
                }).join(' / ');
                roleEl.textContent = roleText === (user.nickname || '') ? '' : roleText;
            }
            try {
                const flash = sessionStorage.getItem('cms_flash');
                if (flash) {
                    sessionStorage.removeItem('cms_flash');
                    toast(flash, 'error');
                }
            } catch (e) {
                // ignore
            }
            applyPermissions();
            document.querySelectorAll('.sidebar a[data-page]').forEach(function (link) {
                if (link.getAttribute('data-page') === active) {
                    link.classList.add('active');
                }
            });
            const logout = document.getElementById('logoutLink');
            if (logout) {
                logout.addEventListener('click', async function (e) {
                    e.preventDefault();
                    try { await CMS_API.post('/auth/logout'); } catch (e) { /* ignore */ }
                    window.location.href = 'login.html';
                });
            }
            return user;
        } catch (e) {
            if (e.status !== 401) toast(e.message, 'error');
            throw e;
        }
    }

    function flattenCategories(tree, level, out) {
        level = level || 1;
        out = out || [];
        (tree || []).forEach(function (node) {
            out.push({
                categoryId: node.categoryId,
                categoryName: node.categoryName,
                level: level,
                status: node.status,
                raw: node
            });
            flattenCategories(node.children, level + 1, out);
        });
        return out;
    }

    function categoryOptions(tree, selectedId, includeEmpty) {
        const list = flattenCategories(tree, 1, []);
        let html = includeEmpty ? '<option value="">全部分类</option>' : '';
        list.forEach(function (item) {
            const prefix = new Array(item.level).join('　');
            html += '<option value="' + item.categoryId + '"' +
                (String(selectedId) === String(item.categoryId) ? ' selected' : '') + '>' +
                prefix + escapeHtml(item.categoryName) + '</option>';
        });
        return html;
    }

    function openModal(id) {
        const el = document.getElementById(id);
        if (el) el.classList.add('open');
    }

    function closeModal(id) {
        const el = document.getElementById(id);
        if (el) el.classList.remove('open');
    }

    function query(name) {
        return new URLSearchParams(window.location.search).get(name);
    }

    window.CMS_UI = {
        user: null,
        escapeHtml: escapeHtml,
        toast: toast,
        formatDateTime: formatDateTime,
        statusBadge: statusBadge,
        statusText: function (status) { return (STATUS[status] || {text: '未知'}).text; },
        hasPerm: hasPerm,
        hasRole: hasRole,
        isAdmin: isAdmin,
        isEditor: isEditor,
        isAuditor: isAuditor,
        isAuthorOnly: isAuthorOnly,
        applyPermissions: applyPermissions,
        requirePerm: requirePerm,
        stripHtml: stripHtml,
        sanitizeHtml: sanitizeHtml,
        initShell: initShell,
        flattenCategories: flattenCategories,
        categoryOptions: categoryOptions,
        openModal: openModal,
        closeModal: closeModal,
        query: query
    };
})();

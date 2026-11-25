(function () {
    const path = window.location.pathname;
    const slash = path.lastIndexOf('/');
    const context = slash >= 0 ? path.substring(0, slash) : '';
    const API_BASE = context + '/api';

    async function request(method, url, body, params) {
        let target = API_BASE + url;
        if (params) {
            const query = new URLSearchParams();
            Object.keys(params).forEach(function (key) {
                const value = params[key];
                if (value !== undefined && value !== null && value !== '') {
                    query.append(key, value);
                }
            });
            const qs = query.toString();
            if (qs) target += (target.indexOf('?') >= 0 ? '&' : '?') + qs;
        }
        const options = {
            method: method,
            credentials: 'same-origin',
            headers: {'Content-Type': 'application/json;charset=UTF-8'}
        };
        if (body !== undefined && body !== null) {
            options.body = JSON.stringify(body);
        }
        let response;
        try {
            response = await fetch(target, options);
        } catch (e) {
            const error = new Error('网络连接失败，请检查服务是否启动');
            error.status = 0;
            throw error;
        }
        const text = await response.text();
        let data = null;
        if (text) {
            try { data = JSON.parse(text); } catch (e) { data = null; }
        }
        if (response.status === 401 && !path.endsWith('login.html')) {
            window.location.href = 'login.html';
            const error = new Error('登录已过期，请重新登录');
            error.status = 401;
            throw error;
        }
        if (!response.ok || !data || data.code !== 200) {
            const error = new Error((data && data.message) || ('请求失败（HTTP ' + response.status + '）'));
            error.status = response.status;
            error.code = data ? data.code : response.status;
            throw error;
        }
        return data.data;
    }

    window.CMS_API = {
        base: API_BASE,
        get: function (url, params) { return request('GET', url, null, params); },
        post: function (url, body) { return request('POST', url, body); },
        put: function (url, body) { return request('PUT', url, body); },
        del: function (url, body) { return request('DELETE', url, body); }
    };
})();

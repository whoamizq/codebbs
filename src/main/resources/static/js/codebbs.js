(() => {
    'use strict';

    const THEME_STORAGE_KEY = 'cb-theme';
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');

    function t(key, fallback) {
        return (window.CB_I18N && window.CB_I18N[key]) ? window.CB_I18N[key] : fallback;
    }

    function resolveTheme(mode) {
        if (mode === 'light' || mode === 'dark') return mode;
        return mediaQuery.matches ? 'dark' : 'light';
    }

    function applyTheme(mode) {
        const safeMode = (mode === 'light' || mode === 'dark' || mode === 'auto') ? mode : 'auto';
        const resolved = resolveTheme(safeMode);
        document.documentElement.setAttribute('data-theme', resolved);
        document.documentElement.setAttribute('data-bs-theme', resolved);
        document.documentElement.setAttribute('data-theme-mode', safeMode);

        const iconEl = document.getElementById('cb-theme-icon');
        if (iconEl) {
            iconEl.className = safeMode === 'auto'
                ? 'bi bi-circle-half'
                : (resolved === 'dark' ? 'bi bi-moon-stars-fill' : 'bi bi-sun-fill');
        }
        document.querySelectorAll('[data-theme-option]').forEach((item) => {
            item.classList.toggle('active', item.getAttribute('data-theme-option') === safeMode);
        });
    }

    window.setThemeMode = function (mode) {
        localStorage.setItem(THEME_STORAGE_KEY, mode);
        applyTheme(mode);
    };

    window.switchLanguage = function (lang) {
        const url = new URL(window.location.href);
        url.searchParams.set('lang', lang);
        window.location.href = url.toString();
    };

    mediaQuery.addEventListener('change', () => {
        if ((localStorage.getItem(THEME_STORAGE_KEY) || 'auto') === 'auto') {
            applyTheme('auto');
        }
    });

    function initKeyboardShortcuts() {
        document.addEventListener('keydown', (event) => {
            if (event.key === '/' && !event.ctrlKey && !event.metaKey && !event.altKey) {
                const tag = document.activeElement?.tagName;
                if (tag === 'INPUT' || tag === 'TEXTAREA' || document.activeElement?.isContentEditable) return;
                const searchInput = document.getElementById('cb-global-search');
                if (searchInput) {
                    event.preventDefault();
                    searchInput.focus();
                }
            }
        });
    }

    function escapeHtml(str) {
        return str
            .replace(/&/g, '&amp;')
            .replace(/</g, '&lt;')
            .replace(/>/g, '&gt;');
    }

    function highlightCodeText(raw) {
        const tokenRegex = /(\/\*[\s\S]*?\*\/|\/\/[^\n]*|#[^\n]*)|("(?:\\.|[^"\\])*"|'(?:\\.|[^'\\])*'|`(?:\\.|[^`\\])*`)|\b(public|private|protected|class|interface|enum|extends|implements|return|if|else|for|while|switch|case|break|continue|try|catch|finally|throw|new|import|package|from|def|async|await|const|let|var|function|export|default|select|insert|update|delete|where|order|by|group|limit|create|table|true|false|null|None|void|static|final)\b|\b(\d+(?:\.\d+)?)\b/g;
        let result = '';
        let lastIndex = 0;
        let match;
        while ((match = tokenRegex.exec(raw)) !== null) {
            if (match.index > lastIndex) {
                result += escapeHtml(raw.slice(lastIndex, match.index));
            }
            if (match[1]) {
                result += `<span class="tok-cmt">${escapeHtml(match[1])}</span>`;
            } else if (match[2]) {
                result += `<span class="tok-str">${escapeHtml(match[2])}</span>`;
            } else if (match[3]) {
                result += `<span class="tok-kw">${escapeHtml(match[3])}</span>`;
            } else if (match[4]) {
                result += `<span class="tok-num">${escapeHtml(match[4])}</span>`;
            }
            lastIndex = tokenRegex.lastIndex;
        }
        if (lastIndex < raw.length) {
            result += escapeHtml(raw.slice(lastIndex));
        }
        return result;
    }

    function enhanceCodeBlocks(container) {
        container.querySelectorAll('pre > code').forEach((codeEl) => {
            const pre = codeEl.parentElement;
            if (!pre || pre.parentElement?.classList.contains('cb-code-wrap')) return;

            const rawText = codeEl.textContent || '';
            const langMatch = (codeEl.className || '').match(/language-([a-zA-Z0-9_+-]+)/);
            const lang = langMatch ? langMatch[1] : 'code';

            codeEl.innerHTML = highlightCodeText(rawText);

            const wrap = document.createElement('div');
            wrap.className = 'cb-code-wrap';

            const header = document.createElement('div');
            header.className = 'cb-code-header';

            const label = document.createElement('span');
            label.textContent = lang;

            const copyBtn = document.createElement('button');
            copyBtn.type = 'button';
            copyBtn.className = 'cb-copy-btn';
            copyBtn.textContent = t('copy', 'Copy');
            copyBtn.addEventListener('click', async () => {
                try {
                    await navigator.clipboard.writeText(rawText);
                    copyBtn.textContent = t('copied', 'Copied ✓');
                    setTimeout(() => { copyBtn.textContent = t('copy', 'Copy'); }, 1600);
                } catch {
                    copyBtn.textContent = t('copyFail', 'Copy failed');
                }
            });

            header.appendChild(label);
            header.appendChild(copyBtn);
            pre.parentNode.insertBefore(wrap, pre);
            wrap.appendChild(header);
            wrap.appendChild(pre);
        });
    }

    function buildArticleToc(container) {
        const tocBox = document.getElementById('article-toc-card');
        const tocList = document.getElementById('article-toc-list');
        if (!tocBox || !tocList) return;

        const headings = container.querySelectorAll('h1, h2, h3');
        if (headings.length < 2) {
            tocBox.classList.add('d-none');
            return;
        }

        tocList.innerHTML = '';
        headings.forEach((h, index) => {
            const id = `section-${index + 1}`;
            h.id = id;
            const link = document.createElement('a');
            link.href = `#${id}`;
            link.className = 'cb-toc-link' + (h.tagName === 'H3' ? ' cb-toc-h3' : '');
            link.textContent = h.textContent || '';
            tocList.appendChild(link);
        });
        tocBox.classList.remove('d-none');
    }

    function renderMarkdown(rawText) {
        const text = rawText || '';
        if (window.marked && window.DOMPurify) {
            const html = window.marked.parse(text, { breaks: true, gfm: true });
            return window.DOMPurify.sanitize(html);
        }
        return escapeHtml(text).replace(/\n/g, '<br>');
    }

    function formatDate(timestamp) {
        if (!timestamp) return '';
        const date = new Date(timestamp);
        const pad = (n) => String(n).padStart(2, '0');
        return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
    }

    function initQuestionMarkdown() {
        const targetEl = document.getElementById('question-markdown-view');
        if (!targetEl) return;
        const sourceEl = document.getElementById('question-markdown-source');
        if (targetEl.getAttribute('data-ssr') !== 'true' && sourceEl) {
            targetEl.innerHTML = renderMarkdown(sourceEl.value);
        }
        enhanceCodeBlocks(targetEl);
        buildArticleToc(targetEl);
    }

    function initCommentMarkdown() {
        document.querySelectorAll('.cb-comment-markdown').forEach((targetEl) => {
            if (targetEl.getAttribute('data-ssr') !== 'true') {
                const sourceEl = targetEl.previousElementSibling;
                if (sourceEl && sourceEl.classList.contains('cb-comment-source')) {
                    targetEl.innerHTML = renderMarkdown(sourceEl.value);
                }
            }
            enhanceCodeBlocks(targetEl);
        });
    }

    async function comment2target(targetId, type, content) {
        const trimmed = (content || '').trim();
        if (!trimmed) {
            alert(t('commentEmpty', 'Reply content cannot be empty'));
            return;
        }
        try {
            const resp = await fetch('/comment', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({ parentId: Number(targetId), content: trimmed, type })
            });
            const data = await resp.json();
            if (data.code === 200) {
                window.location.reload();
            } else if (data.code === 2003) {
                if (confirm(t('loginComment', 'Sign in required. Go to sign in?'))) window.location.href = '/login';
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch (err) {
            console.error(err);
            alert(t('networkError', 'Network request failed'));
        }
    }

    window.postComment = function () {
        comment2target(document.getElementById('question_id')?.value, 1, document.getElementById('comment_content')?.value);
    };

    window.postSubComment = function (btn) {
        const id = btn.getAttribute('data-id');
        comment2target(id, 2, document.getElementById(`input-${id}`)?.value);
    };

    window.toggleQuestionLike = async function (btn) {
        const id = btn.getAttribute('data-id');
        if (!id) return;
        try {
            const resp = await fetch(`/api/questions/${id}/like`, { method: 'POST', headers: { 'Accept': 'application/json' } });
            const data = await resp.json();
            if (data.code === 200 && data.data) {
                btn.classList.toggle('liked', Boolean(data.data.liked));
                const countEl = btn.querySelector('.question-like-count');
                if (countEl) countEl.textContent = data.data.count;
            } else if (data.code === 2003) {
                if (confirm(t('loginLike', 'Sign in required. Go to sign in?'))) window.location.href = '/login';
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        }
    };

    window.toggleQuestionBookmark = async function (btn) {
        const id = btn.getAttribute('data-id');
        if (!id) return;
        try {
            const resp = await fetch(`/api/questions/${id}/bookmark`, { method: 'POST', headers: { 'Accept': 'application/json' } });
            const data = await resp.json();
            if (data.code === 200 && data.data) {
                const active = Boolean(data.data.bookmarked);
                btn.classList.toggle('bookmarked', active);
                const labelEl = btn.querySelector('.bookmark-label');
                if (labelEl) labelEl.textContent = active ? t('bookmarked', 'Bookmarked') : t('bookmark', 'Bookmark');
            } else if (data.code === 2003) {
                if (confirm(t('loginBookmark', 'Sign in required. Go to sign in?'))) window.location.href = '/login';
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        }
    };

    window.deleteQuestion = async function (id) {
        if (!confirm(t('deleteConfirm', 'Delete this post permanently?'))) return;
        try {
            const resp = await fetch(`/api/questions/${id}/delete`, { method: 'POST', headers: { 'Accept': 'application/json' } });
            const data = await resp.json();
            if (data.code === 200) {
                window.location.href = '/';
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        }
    };

    window.deleteComment = async function (id) {
        if (!confirm(t('commentDeleteConfirm', 'Delete this comment?'))) return;
        try {
            const resp = await fetch(`/api/comments/${id}/delete`, { method: 'POST', headers: { 'Accept': 'application/json' } });
            const data = await resp.json();
            if (data.code === 200) {
                window.location.reload();
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        }
    };

    window.generateAiSummary = async function (btn) {
        const id = btn.getAttribute('data-id');
        const lang = btn.getAttribute('data-lang') || 'en';
        const card = document.getElementById('ai-summary-card');
        const body = document.getElementById('ai-summary-body');
        const meta = document.getElementById('ai-summary-meta');
        if (!id || !card || !body) return;

        card.classList.remove('d-none');
        if (card.dataset.loaded === 'true') return;

        btn.disabled = true;
        body.innerHTML = `<span class="cb-muted small">${escapeHtml(t('aiSummaryLoading', 'Generating AI summary...'))}</span>`;
        try {
            const resp = await fetch(`/api/ai/summarize/${id}?lang=${encodeURIComponent(lang)}`, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            const data = await resp.json();
            if (data.code === 200 && data.data && data.data.summary) {
                body.innerHTML = renderMarkdown(data.data.summary);
                if (meta) {
                    const cachedBadge = data.data.cached ? ` · ${t('aiCached', 'Cached')}` : '';
                    meta.textContent = `${data.data.model || ''}${cachedBadge}`;
                }
                card.dataset.loaded = 'true';
            } else {
                body.innerHTML = `<span class="text-danger small">${escapeHtml(data.message || t('networkError', 'Request failed'))}</span>`;
            }
        } catch {
            body.innerHTML = `<span class="text-danger small">${escapeHtml(t('networkError', 'Network request failed'))}</span>`;
        } finally {
            btn.disabled = false;
        }
    };

    window.suggestAiTags = async function (btn) {
        const titleEl = document.getElementById('title');
        const descEl = document.getElementById('description');
        const tagInput = document.getElementById('tag');
        if (!tagInput) return;

        const origHtml = btn.innerHTML;
        btn.disabled = true;
        btn.innerHTML = `<i class="bi bi-hourglass-split"></i><span>${escapeHtml(t('aiSuggestLoading', 'Analyzing...'))}</span>`;
        try {
            const resp = await fetch('/api/ai/suggest-tags', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json', 'Accept': 'application/json' },
                body: JSON.stringify({
                    title: titleEl ? titleEl.value : '',
                    content: descEl ? descEl.value : ''
                })
            });
            const data = await resp.json();
            if (data.code === 200 && data.data && Array.isArray(data.data.tags)) {
                if (data.data.tags.length === 0) {
                    alert(t('aiSuggestEmpty', 'No matching tags found.'));
                } else {
                    const current = tagInput.value.replace(/，/g, ',').split(',').map((s) => s.trim()).filter(Boolean);
                    data.data.tags.forEach((tag) => {
                        if (!current.includes(tag)) current.push(tag);
                    });
                    tagInput.value = current.join(',');
                }
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        } finally {
            btn.disabled = false;
            btn.innerHTML = origHtml;
        }
    };

    window.toggleLike = async function (btn) {
        const commentId = btn.getAttribute('data-id');
        if (!commentId) return;
        try {
            const resp = await fetch(`/api/comments/${commentId}/like`, { method: 'POST', headers: { 'Accept': 'application/json' } });
            const data = await resp.json();
            if (data.code === 200 && data.data) {
                btn.classList.toggle('liked', Boolean(data.data.liked));
                const countEl = btn.querySelector('.like-count');
                if (countEl) countEl.textContent = data.data.count;
            } else if (data.code === 2003) {
                if (confirm(t('loginLike', 'Sign in required. Go to sign in?'))) window.location.href = '/login';
            } else {
                alert(data.message || t('networkError', 'Request failed'));
            }
        } catch {
            alert(t('networkError', 'Network request failed'));
        }
    };

    window.toggleSubComments = async function (btn) {
        const id = btn.getAttribute('data-id');
        const panel = document.getElementById(`comment-${id}`);
        const listEl = document.getElementById(`sub-comment-list-${id}`);
        if (!panel || !listEl) return;

        if (!panel.classList.contains('d-none')) {
            panel.classList.add('d-none');
            return;
        }
        panel.classList.remove('d-none');
        if (listEl.dataset.loaded === 'true') return;

        listEl.textContent = t('subLoading', 'Loading...');
        try {
            const resp = await fetch(`/comment/${id}`, { headers: { 'Accept': 'application/json' } });
            const result = await resp.json();
            listEl.innerHTML = '';
            const items = Array.isArray(result.data) ? result.data.slice().reverse() : [];

            if (items.length === 0) {
                const empty = document.createElement('div');
                empty.className = 'cb-muted small py-2';
                empty.textContent = t('subEmpty', 'No follow-up replies yet');
                listEl.appendChild(empty);
            } else {
                items.forEach((item) => {
                    const row = document.createElement('div');
                    row.className = 'd-flex gap-2 py-2 border-bottom';

                    const avatar = document.createElement('img');
                    avatar.className = 'cb-avatar-sm' + (item.user && item.user.admin ? ' cb-avatar-admin' : '');
                    avatar.alt = 'avatar';
                    avatar.src = (item.user && (item.user.effectiveAvatarUrl || item.user.avatarUrl))
                        ? (item.user.effectiveAvatarUrl || item.user.avatarUrl)
                        : '/images/default-avatar.png';

                    const body = document.createElement('div');
                    body.className = 'flex-grow-1';

                    const header = document.createElement('div');
                    header.className = 'd-flex justify-content-between align-items-center';

                    const nameWrap = document.createElement('span');
                    nameWrap.className = 'd-inline-flex align-items-center gap-1';
                    const displayName = (item.user && item.user.name) ? item.user.name : t('anonymous', 'Anonymous');
                    if (item.user && item.user.id) {
                        const nameLink = document.createElement('a');
                        nameLink.href = `/user/${item.user.id}`;
                        nameLink.className = 'fw-semibold small cb-user-link';
                        nameLink.textContent = displayName;
                        nameWrap.appendChild(nameLink);
                    } else {
                        const nameSpan = document.createElement('span');
                        nameSpan.className = 'fw-semibold small';
                        nameSpan.textContent = displayName;
                        nameWrap.appendChild(nameSpan);
                    }
                    if (item.user && item.user.admin) {
                        const badge = document.createElement('span');
                        badge.className = 'cb-badge-admin';
                        badge.innerHTML = '<i class="bi bi-award-fill"></i>';
                        nameWrap.appendChild(badge);
                    }

                    const timeEl = document.createElement('span');
                    timeEl.className = 'cb-muted small cb-mono';
                    timeEl.textContent = formatDate(item.gmtCreate);

                    const contentEl = document.createElement('div');
                    contentEl.className = 'small mt-1';
                    contentEl.textContent = item.content || '';

                    header.appendChild(nameWrap);
                    header.appendChild(timeEl);
                    body.appendChild(header);
                    body.appendChild(contentEl);
                    row.appendChild(avatar);
                    row.appendChild(body);
                    listEl.appendChild(row);
                });
            }
            listEl.dataset.loaded = 'true';
        } catch {
            listEl.textContent = t('subFail', 'Failed to load replies');
        }
    };

    window.showSelectTag = function () {
        document.getElementById('select-tag')?.classList.remove('d-none');
    };

    window.selectTag = function (el) {
        const value = el.getAttribute('data-tag');
        const input = document.getElementById('tag');
        if (!value || !input) return;
        const current = input.value.replace(/，/g, ',').split(',').map((tItem) => tItem.trim()).filter(Boolean);
        if (!current.includes(value)) {
            current.push(value);
            input.value = current.join(',');
        }
    };

    function initMarkdownEditor() {
        const textarea = document.getElementById('description');
        const preview = document.getElementById('editor-preview');
        const previewToggle = document.getElementById('btn-toggle-preview');
        const uploadInput = document.getElementById('editor-image-input');
        const uploadBtn = document.getElementById('btn-upload-image');
        const statusEl = document.getElementById('editor-upload-status');
        if (!textarea) return;

        function insertText(before, after, placeholder) {
            const start = textarea.selectionStart;
            const end = textarea.selectionEnd;
            const selected = textarea.value.substring(start, end) || placeholder || '';
            textarea.setRangeText(before + selected + after, start, end, 'end');
            textarea.focus();
        }

        document.querySelectorAll('[data-md-action]').forEach((btn) => {
            btn.addEventListener('click', () => {
                switch (btn.getAttribute('data-md-action')) {
                    case 'bold': insertText('**', '**', 'bold text'); break;
                    case 'italic': insertText('*', '*', 'italic text'); break;
                    case 'heading': insertText('\n## ', '\n', 'Heading'); break;
                    case 'code': insertText('\n```java\n', '\n```\n', '// code or prompt'); break;
                    case 'quote': insertText('\n> ', '\n', 'Key takeaway'); break;
                    case 'link': insertText('[', '](https://example.com)', 'link label'); break;
                    case 'list': insertText('\n- ', '\n', 'Item'); break;
                    default: break;
                }
            });
        });

        if (previewToggle && preview) {
            previewToggle.addEventListener('click', () => {
                const isPreviewVisible = !preview.classList.contains('d-none');
                if (isPreviewVisible) {
                    preview.classList.add('d-none');
                    textarea.classList.remove('d-none');
                    previewToggle.classList.remove('cb-btn-primary');
                    previewToggle.classList.add('cb-btn-ghost');
                } else {
                    preview.innerHTML = renderMarkdown(textarea.value);
                    enhanceCodeBlocks(preview);
                    textarea.classList.add('d-none');
                    preview.classList.remove('d-none');
                    previewToggle.classList.remove('cb-btn-ghost');
                    previewToggle.classList.add('cb-btn-primary');
                }
            });
        }

        async function uploadImageFile(file) {
            if (!file) return;
            const formData = new FormData();
            formData.append('file', file);
            if (statusEl) statusEl.textContent = t('uploading', 'Uploading...');
            try {
                const resp = await fetch('/file/upload', { method: 'POST', body: formData });
                const result = await resp.json();
                if (result.success === 1 && result.url) {
                    insertText(`\n![${file.name || 'image'}](${result.url})\n`, '', '');
                    if (statusEl) statusEl.textContent = t('uploadOk', 'Uploaded');
                } else {
                    alert(result.message || t('uploadFail', 'Upload failed'));
                    if (statusEl) statusEl.textContent = '';
                }
            } catch {
                alert(t('uploadFail', 'Upload failed'));
                if (statusEl) statusEl.textContent = '';
            }
        }

        if (uploadBtn && uploadInput) {
            uploadBtn.addEventListener('click', () => uploadInput.click());
            uploadInput.addEventListener('change', () => {
                if (uploadInput.files && uploadInput.files[0]) {
                    uploadImageFile(uploadInput.files[0]);
                    uploadInput.value = '';
                }
            });
        }

        textarea.addEventListener('paste', (event) => {
            const items = event.clipboardData?.items;
            if (!items) return;
            for (const item of items) {
                if (item.type && item.type.startsWith('image/')) {
                    event.preventDefault();
                    uploadImageFile(item.getAsFile());
                    break;
                }
            }
        });
    }

    document.addEventListener('DOMContentLoaded', () => {
        applyTheme(localStorage.getItem(THEME_STORAGE_KEY) || 'auto');
        initKeyboardShortcuts();
        initQuestionMarkdown();
        initCommentMarkdown();
        initMarkdownEditor();
    });
})();

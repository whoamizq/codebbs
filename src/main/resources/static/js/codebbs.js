(() => {
    'use strict';

    const THEME_STORAGE_KEY = 'cb-theme';
    const mediaQuery = window.matchMedia('(prefers-color-scheme: dark)');

    function resolveTheme(mode) {
        if (mode === 'light' || mode === 'dark') {
            return mode;
        }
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

    mediaQuery.addEventListener('change', () => {
        const current = localStorage.getItem(THEME_STORAGE_KEY) || 'auto';
        if (current === 'auto') {
            applyTheme('auto');
        }
    });

    /**
     * Press "/" anywhere outside inputs to focus search bar (Arena/GitHub style).
     */
    function initKeyboardShortcuts() {
        document.addEventListener('keydown', (event) => {
            if (event.key === '/' && !event.ctrlKey && !event.metaKey && !event.altKey) {
                const tag = document.activeElement?.tagName;
                if (tag === 'INPUT' || tag === 'TEXTAREA' || document.activeElement?.isContentEditable) {
                    return;
                }
                const searchInput = document.getElementById('cb-global-search');
                if (searchInput) {
                    event.preventDefault();
                    searchInput.focus();
                }
            }
        });
    }

    /**
     * Render Markdown safely with marked + DOMPurify.
     */
    function renderMarkdown(rawText) {
        const text = rawText || '';
        if (window.marked && window.DOMPurify) {
            const html = window.marked.parse(text, { breaks: true, gfm: true });
            return window.DOMPurify.sanitize(html);
        }
        const div = document.createElement('div');
        div.textContent = text;
        return div.innerHTML.replace(/\n/g, '<br>');
    }

    function formatDate(timestamp) {
        if (!timestamp) return '';
        const date = new Date(timestamp);
        const pad = (n) => String(n).padStart(2, '0');
        return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
    }

    function initQuestionMarkdown() {
        const sourceEl = document.getElementById('question-markdown-source');
        const targetEl = document.getElementById('question-markdown-view');
        if (sourceEl && targetEl) {
            targetEl.innerHTML = renderMarkdown(sourceEl.value);
        }
    }

    async function comment2target(targetId, type, content) {
        const trimmed = (content || '').trim();
        if (!trimmed) {
            alert('回复内容不能为空');
            return;
        }
        try {
            const resp = await fetch('/comment', {
                method: 'POST',
                headers: {
                    'Content-Type': 'application/json',
                    'Accept': 'application/json'
                },
                body: JSON.stringify({
                    parentId: Number(targetId),
                    content: trimmed,
                    type: type
                })
            });
            const data = await resp.json();
            if (data.code === 200) {
                window.location.reload();
            } else if (data.code === 2003) {
                if (confirm('当前操作需要登录，是否前往登录页面？')) {
                    window.location.href = '/login';
                }
            } else {
                alert(data.message || '提交失败');
            }
        } catch (err) {
            console.error(err);
            alert('网络请求失败，请稍后重试');
        }
    }

    window.postComment = function () {
        const questionId = document.getElementById('question_id')?.value;
        const content = document.getElementById('comment_content')?.value;
        comment2target(questionId, 1, content);
    };

    window.postSubComment = function (btn) {
        const commentId = btn.getAttribute('data-id');
        const input = document.getElementById(`input-${commentId}`);
        comment2target(commentId, 2, input ? input.value : '');
    };

    window.toggleLike = async function (btn) {
        const commentId = btn.getAttribute('data-id');
        if (!commentId) return;
        try {
            const resp = await fetch(`/api/comments/${commentId}/like`, {
                method: 'POST',
                headers: { 'Accept': 'application/json' }
            });
            const data = await resp.json();
            if (data.code === 200 && data.data) {
                btn.classList.toggle('liked', Boolean(data.data.liked));
                const countEl = btn.querySelector('.like-count');
                if (countEl) {
                    countEl.textContent = data.data.count;
                }
            } else if (data.code === 2003) {
                if (confirm('点赞需要登录，是否前往登录页面？')) {
                    window.location.href = '/login';
                }
            } else {
                alert(data.message || '操作失败');
            }
        } catch (err) {
            console.error(err);
            alert('网络请求失败');
        }
    };

    window.toggleSubComments = async function (btn) {
        const id = btn.getAttribute('data-id');
        const panel = document.getElementById(`comment-${id}`);
        const listEl = document.getElementById(`sub-comment-list-${id}`);
        if (!panel || !listEl) return;

        const isOpen = !panel.classList.contains('d-none');
        if (isOpen) {
            panel.classList.add('d-none');
            return;
        }

        panel.classList.remove('d-none');
        if (listEl.dataset.loaded === 'true') {
            return;
        }

        listEl.textContent = '加载中...';
        try {
            const resp = await fetch(`/comment/${id}`, {
                headers: { 'Accept': 'application/json' }
            });
            const result = await resp.json();
            listEl.innerHTML = '';
            const items = Array.isArray(result.data) ? result.data.slice().reverse() : [];

            if (items.length === 0) {
                const empty = document.createElement('div');
                empty.className = 'cb-muted small py-2';
                empty.textContent = '暂无二级回复';
                listEl.appendChild(empty);
            } else {
                items.forEach((item) => {
                    const row = document.createElement('div');
                    row.className = 'd-flex gap-2 py-2 border-bottom';

                    const avatar = document.createElement('img');
                    avatar.className = 'cb-avatar-sm';
                    avatar.alt = 'avatar';
                    avatar.src = (item.user && item.user.avatarUrl) ? item.user.avatarUrl : '/images/default-avatar.png';

                    const body = document.createElement('div');
                    body.className = 'flex-grow-1';

                    const header = document.createElement('div');
                    header.className = 'd-flex justify-content-between align-items-center';

                    const nameEl = document.createElement('span');
                    nameEl.className = 'fw-semibold small';
                    nameEl.textContent = (item.user && item.user.name) ? item.user.name : '匿名用户';

                    const timeEl = document.createElement('span');
                    timeEl.className = 'cb-muted small cb-mono';
                    timeEl.textContent = formatDate(item.gmtCreate);

                    const contentEl = document.createElement('div');
                    contentEl.className = 'small mt-1';
                    contentEl.textContent = item.content || '';

                    header.appendChild(nameEl);
                    header.appendChild(timeEl);
                    body.appendChild(header);
                    body.appendChild(contentEl);
                    row.appendChild(avatar);
                    row.appendChild(body);
                    listEl.appendChild(row);
                });
            }
            listEl.dataset.loaded = 'true';
        } catch (err) {
            console.error(err);
            listEl.textContent = '加载失败，请重试';
        }
    };

    window.showSelectTag = function () {
        const el = document.getElementById('select-tag');
        if (el) el.classList.remove('d-none');
    };

    window.selectTag = function (el) {
        const value = el.getAttribute('data-tag');
        const input = document.getElementById('tag');
        if (!value || !input) return;
        const current = input.value
            .replace(/，/g, ',')
            .split(',')
            .map((t) => t.trim())
            .filter(Boolean);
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
            const replacement = before + selected + after;
            textarea.setRangeText(replacement, start, end, 'end');
            textarea.focus();
        }

        document.querySelectorAll('[data-md-action]').forEach((btn) => {
            btn.addEventListener('click', () => {
                const action = btn.getAttribute('data-md-action');
                switch (action) {
                    case 'bold': insertText('**', '**', '加粗文本'); break;
                    case 'italic': insertText('*', '*', '斜体文本'); break;
                    case 'heading': insertText('\n## ', '\n', '小节标题'); break;
                    case 'code': insertText('\n```java\n', '\n```\n', '// 贴入代码或 Prompt'); break;
                    case 'quote': insertText('\n> ', '\n', '引用或关键结论'); break;
                    case 'link': insertText('[', '](https://example.com)', '链接描述'); break;
                    case 'list': insertText('\n- ', '\n', '要点内容'); break;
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
            if (statusEl) statusEl.textContent = '图片上传中...';
            try {
                const resp = await fetch('/file/upload', {
                    method: 'POST',
                    body: formData
                });
                const result = await resp.json();
                if (result.success === 1 && result.url) {
                    insertText(`\n![${file.name || 'image'}](${result.url})\n`, '', '');
                    if (statusEl) statusEl.textContent = '上传成功';
                } else {
                    alert(result.message || '图片上传失败');
                    if (statusEl) statusEl.textContent = '';
                }
            } catch (err) {
                console.error(err);
                alert('图片上传失败，请检查登录状态或文件大小');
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
        initMarkdownEditor();
    });
})();

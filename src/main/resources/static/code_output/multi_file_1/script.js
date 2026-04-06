// 留言板应用
document.addEventListener('DOMContentLoaded', function() {
    // DOM元素
    const messageForm = document.getElementById('messageForm');
    const nameInput = document.getElementById('name');
    const messageInput = document.getElementById('message');
    const messagesContainer = document.getElementById('messagesContainer');
    const messageCount = document.getElementById('messageCount');
    const clearBtn = document.getElementById('clearBtn');
    const messageTemplate = document.getElementById('messageTemplate');
    
    // 从本地存储加载留言或初始化空数组
    let messages = JSON.parse(localStorage.getItem('messages')) || [];
    
    // 初始化：显示已有留言
    renderMessages();
    
    // 表单提交事件
    messageForm.addEventListener('submit', function(e) {
        e.preventDefault();
        
        // 获取表单数据
        const name = nameInput.value.trim();
        const message = messageInput.value.trim();
        
        // 验证输入
        if (!name || !message) {
            alert('请填写姓名和留言内容');
            return;
        }
        
        // 创建新留言对象
        const newMessage = {
            id: Date.now(), // 使用时间戳作为唯一ID
            name: name,
            message: message,
            time: new Date().toLocaleString('zh-CN')
        };
        
        // 添加到留言数组
        messages.unshift(newMessage); // 新留言放在最前面
        
        // 保存到本地存储
        saveMessages();
        
        // 重新渲染留言列表
        renderMessages();
        
        // 清空表单
        messageForm.reset();
        
        // 显示成功提示
        showNotification('留言发布成功！');
    });
    
    // 清空留言板按钮事件
    clearBtn.addEventListener('click', function() {
        if (messages.length === 0) {
            showNotification('留言板已经是空的');
            return;
        }
        
        if (confirm('确定要清空所有留言吗？此操作不可撤销。')) {
            messages = [];
            saveMessages();
            renderMessages();
            showNotification('留言板已清空');
        }
    });
    
    // 渲染留言列表
    function renderMessages() {
        // 更新留言计数
        messageCount.textContent = messages.length;
        
        // 清空留言容器
        messagesContainer.innerHTML = '';
        
        // 如果没有留言，显示空状态
        if (messages.length === 0) {
            const emptyState = document.createElement('div');
            emptyState.className = 'empty-state';
            emptyState.innerHTML = `
                <i class="fas fa-inbox"></i>
                <p>暂无留言，快来发布第一条吧！</p>
            `;
            messagesContainer.appendChild(emptyState);
            return;
        }
        
        // 渲染每条留言
        messages.forEach(message => {
            // 克隆模板
            const messageElement = messageTemplate.content.cloneNode(true);
            
            // 填充数据
            messageElement.querySelector('.user-name').textContent = message.name;
            messageElement.querySelector('.message-time').textContent = message.time;
            messageElement.querySelector('.message-text').textContent = message.message;
            
            // 添加删除按钮事件
            const deleteBtn = messageElement.querySelector('.delete-btn');
            deleteBtn.addEventListener('click', function() {
                deleteMessage(message.id);
            });
            
            // 添加到容器
            messagesContainer.appendChild(messageElement);
        });
    }
    
    // 删除留言
    function deleteMessage(id) {
        if (confirm('确定要删除这条留言吗？')) {
            // 过滤掉要删除的留言
            messages = messages.filter(message => message.id !== id);
            
            // 保存到本地存储
            saveMessages();
            
            // 重新渲染留言列表
            renderMessages();
            
            // 显示通知
            showNotification('留言已删除');
        }
    }
    
    // 保存留言到本地存储
    function saveMessages() {
        localStorage.setItem('messages', JSON.stringify(messages));
    }
    
    // 显示通知
    function showNotification(text) {
        // 创建通知元素
        const notification = document.createElement('div');
        notification.className = 'notification';
        notification.textContent = text;
        
        // 添加样式
        notification.style.cssText = `
            position: fixed;
            top: 20px;
            right: 20px;
            background-color: #4CAF50;
            color: white;
            padding: 15px 25px;
            border-radius: 8px;
            box-shadow: 0 5px 15px rgba(0,0,0,0.2);
            z-index: 1000;
            animation: slideIn 0.3s ease, fadeOut 0.3s ease 2.7s;
            animation-fill-mode: forwards;
        `;
        
        // 添加动画关键帧
        const style = document.createElement('style');
        style.textContent = `
            @keyframes slideIn {
                from { transform: translateX(100%); opacity: 0; }
                to { transform: translateX(0); opacity: 1; }
            }
            @keyframes fadeOut {
                from { opacity: 1; }
                to { opacity: 0; }
            }
        `;
        document.head.appendChild(style);
        
        // 添加到页面
        document.body.appendChild(notification);
        
        // 3秒后移除通知
        setTimeout(() => {
            if (notification.parentNode) {
                notification.parentNode.removeChild(notification);
            }
            if (style.parentNode) {
                style.parentNode.removeChild(style);
            }
        }, 3000);
    }
    
    // 添加一些示例留言（仅当留言板为空时）
    if (messages.length === 0) {
        const exampleMessages = [
            {
                id: 1,
                name: "张三",
                message: "这个留言板设计得很不错，界面简洁美观！",
                time: new Date(Date.now() - 86400000).toLocaleString('zh-CN') // 1天前
            },
            {
                id: 2,
                name: "李四",
                message: "使用本地存储保存数据，刷新页面也不会丢失留言，太方便了！",
                time: new Date(Date.now() - 172800000).toLocaleString('zh-CN') // 2天前
            },
            {
                id: 3,
                name: "王五",
                message: "响应式设计做得很好，在手机和电脑上都能完美显示。",
                time: new Date(Date.now() - 259200000).toLocaleString('zh-CN') // 3天前
            }
        ];
        
        messages = exampleMessages;
        saveMessages();
        renderMessages();
    }
});
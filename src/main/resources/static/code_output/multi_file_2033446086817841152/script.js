// 获取 DOM 元素
const messageForm = document.getElementById('messageForm');
const nameInput = document.getElementById('name');
const messageInput = document.getElementById('message');
const messagesContainer = document.getElementById('messagesContainer');

// 初始化留言数组，从 localStorage 加载或使用默认示例
let messages = JSON.parse(localStorage.getItem('messages')) || [
    { name: '张三', content: '这是一个示例留言，欢迎使用本留言板！', date: '2023-10-01 10:00' }
];

// 页面加载时渲染留言
function renderMessages() {
    messagesContainer.innerHTML = ''; // 清空当前内容
    messages.forEach((msg, index) => {
        const messageElement = document.createElement('div');
        messageElement.className = 'message-item';
        messageElement.innerHTML = `
            <div class="message-header">
                <span class="message-name">${msg.name}</span>
                <span class="message-date">${msg.date}</span>
            </div>
            <p class="message-content">${msg.content}</p>
        `;
        messagesContainer.appendChild(messageElement);
    });
}

// 添加新留言
function addMessage(name, content) {
    const now = new Date();
    const dateString = now.toLocaleDateString('zh-CN') + ' ' + now.toLocaleTimeString('zh-CN', { hour: '2-digit', minute: '2-digit' });
    const newMessage = { name, content, date: dateString };
    messages.unshift(newMessage); // 将新留言添加到数组开头
    localStorage.setItem('messages', JSON.stringify(messages)); // 保存到 localStorage
    renderMessages(); // 重新渲染留言列表
}

// 表单提交事件处理
messageForm.addEventListener('submit', function(event) {
    event.preventDefault(); // 阻止表单默认提交行为
    
    const name = nameInput.value.trim();
    const message = messageInput.value.trim();
    
    if (name && message) {
        addMessage(name, message);
        // 清空表单输入
        nameInput.value = '';
        messageInput.value = '';
        // 可选：滚动到留言列表顶部
        messagesContainer.scrollIntoView({ behavior: 'smooth' });
    } else {
        alert('请填写姓名和留言内容！');
    }
});

// 页面加载完成后初始化渲染
window.addEventListener('DOMContentLoaded', renderMessages);
"use strict";

// 拦截带有 data-confirm 属性的表单提交，弹出二次确认提示（如删除商品、取消订单、停用账号）
document.addEventListener("submit", (event) => {
    const prompt = event.submitter?.dataset.confirm || event.target.dataset.confirm;
    if (prompt && !window.confirm(prompt)) {
        event.preventDefault();
    }
});

// 发布/编辑页商品图片上传校验（5 MB 上限）与本地即时预览
const upload = document.querySelector("#upload-image");
const preview = document.querySelector("#upload-preview");
const placeholder = document.querySelector("#upload-placeholder");
if (upload && preview && placeholder) {
    const originalImage = preview.getAttribute("src");
    let previewUrl = null;
    upload.addEventListener("change", () => {
        // 释放上一次生成的临时对象 URL，避免内存泄漏
        if (previewUrl) {
            URL.revokeObjectURL(previewUrl);
            previewUrl = null;
        }

        const image = upload.files[0];
        upload.setCustomValidity("");
        if (image && image.size > 5 * 1024 * 1024) {
            upload.setCustomValidity("图片大小不能超过 5 MB。");
            upload.reportValidity();
        } else if (image && ["image/jpeg", "image/png", "image/webp"].includes(image.type)) {
            previewUrl = URL.createObjectURL(image);
        }

        // 未选择新图或校验失败时回退显示原有图片
        const source = previewUrl || originalImage;
        if (source) {
            preview.src = source;
        } else {
            preview.removeAttribute("src");
        }
        preview.hidden = !source;
        placeholder.hidden = !!source;
    });
}


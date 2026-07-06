-- Clean remaining legacy mojibake rows that are visible in notification and inspection pages.

UPDATE notifications
SET title = '赊销审批结果',
    content = '您的赊销申请已通过'
WHERE id = 12;

UPDATE notifications
SET title = '赊销审批通过',
    content = '您的赊销申请(¥10,500)已自动通过'
WHERE id = 20;

UPDATE notifications
SET title = '退货处理通知',
    content = '订单 SO20260701002 退货申请已提交'
WHERE id = 21;

UPDATE purchase_inspections
SET inspector = '质检员张敏'
WHERE id = 2;

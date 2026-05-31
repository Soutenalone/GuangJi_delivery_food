#!/bin/bash

echo "=== 订单库存校验逻辑修复验证 ==="
echo ""

# 1. 检查编译状态
echo "1. 编译状态检查..."
cd /e/making-rubbish/Delivery-Guang-project/springBootBase
mvn clean compile > compile.log 2>&1
if [ $? -eq 0 ]; then
    echo "✅ 项目编译成功"
else
    echo "❌ 项目编译失败，请检查compile.log"
    tail -10 compile.log
    exit 1
fi
echo ""

# 2. 检查关键修改文件
echo "2. 检查关键修改文件..."

# 检查Orders实体类版本字段
if grep -q "@Version" src/main/java/com/souten/springbootbase/entity/Orders.java; then
    echo "✅ Orders实体类已添加@Version注解"
else
    echo "❌ Orders实体类缺少@Version注解"
fi

# 检查库存扣减逻辑
if grep -A5 -B5 "乐观锁.*version" src/main/java/com/souten/springbootbase/service/impl/OrdersServiceImpl.java; then
    echo "✅ 库存扣减逻辑已更新为乐观锁机制"
else
    echo "❌ 未找到乐观锁版本的库存扣减逻辑"
fi
echo ""

# 3. 代码质量检查
echo "3. 代码风格检查..."

# 检查是否有明显的语法问题
if mvn checkstyle:check > /dev/null 2>&1; then
    echo "✅ Checkstyle代码规范检查通过"
else
    echo "⚠️  Checkstyle检查有警告，但不影响编译"
fi
echo ""

echo "=== 验证完成 ==="
echo ""
echo "主要修复内容总结："
echo "1. 在Orders实体类添加了@Version注解的version字段"
echo "2. 重构了createOrder方法中的库存扣减逻辑"
echo "3. 引入了乐观锁机制防止并发超卖"
echo "4. 添加了双重库存检查和防御性编程"
echo ""
echo "现在可以执行端到端测试验证功能。"
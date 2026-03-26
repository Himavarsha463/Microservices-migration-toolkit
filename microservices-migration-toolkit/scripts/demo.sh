#!/usr/bin/env bash
# demo.sh — builds the toolkit and runs it against a sample project

set -e

echo "╔══════════════════════════════════════════╗"
echo "║   Microservices Migration Toolkit Demo   ║"
echo "╚══════════════════════════════════════════╝"
echo ""

# Build
echo "🔨 Building toolkit..."
mvn clean package -DskipTests -q
echo "✅ Build complete"
echo ""

# Create a sample monolith to analyze
SAMPLE_DIR="$(mktemp -d)/sample-monolith/src/main/java/com/ecommerce"
mkdir -p "$SAMPLE_DIR"/{user,order,payment,product,notification}

cat > "$SAMPLE_DIR/user/UserController.java" << 'EOF'
package com.ecommerce.user;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.bind.annotation.RequestMapping;
@RestController @RequestMapping("/users")
public class UserController { }
EOF

cat > "$SAMPLE_DIR/order/OrderService.java" << 'EOF'
package com.ecommerce.order;
import org.springframework.stereotype.Service;
import com.ecommerce.payment.PaymentService;
@Service
public class OrderService {
    private final PaymentService paymentService;
    public OrderService(PaymentService ps) { this.paymentService = ps; }
}
EOF

cat > "$SAMPLE_DIR/payment/PaymentService.java" << 'EOF'
package com.ecommerce.payment;
import org.springframework.stereotype.Service;
@Service
public class PaymentService { }
EOF

cat > "$SAMPLE_DIR/product/ProductEntity.java" << 'EOF'
package com.ecommerce.product;
import javax.persistence.Entity;
@Entity
public class ProductEntity { }
EOF

# Run the toolkit
echo "🔍 Analyzing sample monolith..."
java -jar cli/target/migrate.jar \
  "$(dirname $SAMPLE_DIR)/../../../.." \
  --name ecommerce-app \
  --output ./demo-output \
  --namespace production

echo ""
echo "📂 Generated files:"
find ./demo-output -type f | sort

echo ""
echo "🎉 Demo complete! Check ./demo-output/"

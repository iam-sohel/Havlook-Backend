package com.gesmio.havlook.order_module;

import com.gesmio.havlook.address_module.entity.Address;
import com.gesmio.havlook.address_module.repository.AddressRepository;

import com.gesmio.havlook.cart_module.Cart;
import com.gesmio.havlook.cart_module.CartItem;
import com.gesmio.havlook.cart_module.CartRepository;

import com.gesmio.havlook.customer_module.entity.Customer;
import com.gesmio.havlook.customer_module.repository.CustomerRepository;

import com.gesmio.havlook.discount_module.DiscountType;
import com.gesmio.havlook.discount_module.ProductVariantDiscountEntity;
import com.gesmio.havlook.discount_module.ProductVariantDiscountRepository;

import com.gesmio.havlook.delivery_module.service.DeliveryService;

import com.gesmio.havlook.order_module.dto.OrderCreateRequestDTO;
import com.gesmio.havlook.order_module.dto.OrderItemResponseDTO;
import com.gesmio.havlook.order_module.dto.OrderResponseDTO;
import com.gesmio.havlook.order_module.exceptions.InvalidOrderStatusException;
import com.gesmio.havlook.order_module.exceptions.OrderCancellationException;
import com.gesmio.havlook.order_module.exceptions.OrderNotFoundException;
import com.gesmio.havlook.order_module.exceptions.OrderValidationException;

import com.gesmio.havlook.payment_module.entity.PaymentStatusEnum;
import com.gesmio.havlook.payment_module.repository.PaymentTransactionRepository;
import com.gesmio.havlook.product_module.productPrice.entity.ProductVariantPriceEntity;
import com.gesmio.havlook.product_module.productPrice.repository.ProductVariantPriceRepository;

import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantEntity;
import com.gesmio.havlook.product_module.productVariant.entity.ProductVariantStatus;
import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;

import com.gesmio.havlook.seller_module.inventory_module.service.InventoryService;
import com.gesmio.havlook.seller_module.payment_module.service.SellerEarningService;

import com.gesmio.havlook.user_module.entity.User;
import com.gesmio.havlook.user_module.repository.UserRepository;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class OrderServiceImpl implements OrderService {

    private static final int MONEY_SCALE = 2;

    private static final BigDecimal ZERO =
            BigDecimal.ZERO.setScale(
                    MONEY_SCALE,
                    RoundingMode.HALF_UP
            );

    private static final BigDecimal TAX_AMOUNT = ZERO;

    private static final int PAYMENT_WINDOW_MINUTES = 15;

    private final OrderRepository orderRepository;
    private final CartRepository cartRepository;
    private final AddressRepository addressRepository;
    private final CustomerRepository customerRepository;
    private final UserRepository userRepository;
    private final InventoryService inventoryService;
    private final ProductVariantRepository productVariantRepository;
    private final ProductVariantPriceRepository productVariantPriceRepository;
    private final ProductVariantDiscountRepository productVariantDiscountRepository;
    private final DeliveryService deliveryService;

    @Autowired(required = false)
    private SellerEarningService sellerEarningService;

    @Autowired(required = false)
    private PaymentTransactionRepository paymentTransactionRepository;

    @Autowired
    public OrderServiceImpl(
            OrderRepository orderRepository,
            CartRepository cartRepository,
            AddressRepository addressRepository,
            CustomerRepository customerRepository,
            UserRepository userRepository,
            InventoryService inventoryService,
            ProductVariantRepository productVariantRepository,
            ProductVariantPriceRepository productVariantPriceRepository,
            ProductVariantDiscountRepository productVariantDiscountRepository,
            DeliveryService deliveryService
    ) {
        this.orderRepository = orderRepository;
        this.cartRepository = cartRepository;
        this.addressRepository = addressRepository;
        this.customerRepository = customerRepository;
        this.userRepository = userRepository;
        this.inventoryService = inventoryService;
        this.productVariantRepository = productVariantRepository;
        this.productVariantPriceRepository = productVariantPriceRepository;
        this.productVariantDiscountRepository = productVariantDiscountRepository;
        this.deliveryService = deliveryService;
    }

    // =========================================================
    // CREATE ORDER
    // =========================================================

    @Override
    @Transactional
    public OrderResponseDTO createOrder(
            String userIdentifier,
            OrderCreateRequestDTO request
    ) {

        validateUserIdentifier(userIdentifier);

        if (request == null || request.getAddressId() == null) {
            throw new OrderValidationException(
                    "Address ID is required"
            );
        }

        if (request.getPaymentMethod() == null) {
            throw new OrderValidationException(
                    "Payment method is required"
            );
        }

        validateId(request.getAddressId());

        User user = getUser(userIdentifier);

        Customer customer = customerRepository
                .findByUserId(user.getId())
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Customer profile not found"
                        )
                );

        if (!customer.isActive()) {
            throw new OrderValidationException("Customer account is inactive");
        }

        Address address = addressRepository
                .findByIdAndCustomer(
                        request.getAddressId(),
                        customer
                )
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Shipping address not found"
                        )
                );

        Cart cart = cartRepository
                .findByUserForUpdate(user)
                .orElseThrow(() ->
                        new OrderNotFoundException(
                                "Cart not found"
                        )
                );

        validateCart(cart);

        PricingResult pricing = calculatePricing(cart);

        /*
         * Reserve stock in one batch before creating the order.
         * The returned map associates each product variant ID
         * with the exact InventoryItem ID selected for it.
         */
        Map<Long, Long> inventoryAllocations = reserveInventory(cart);

        LocalDateTime now = LocalDateTime.now();

        LocalDateTime paymentExpiresAt = null;

        if (request.getPaymentMethod() == PaymentMethod.ONLINE) {
            paymentExpiresAt =
                    now.plusMinutes(PAYMENT_WINDOW_MINUTES);
        }

        OrderStatus initialOrderStatus =
                request.getPaymentMethod() == PaymentMethod.COD
                        ? OrderStatus.CONFIRMED
                        : OrderStatus.PENDING;

        OrderEntity order = OrderEntity.builder()
                .orderNumber(generateOrderNumber())
                .user(user)
                .status(initialOrderStatus)
                .paymentMethod(request.getPaymentMethod())
                .paymentStatus(PaymentStatus.PENDING)
                .paymentExpiresAt(paymentExpiresAt)

                .shippingFullName(address.getFullName())
                .shippingPhoneNumber(address.getPhoneNumber())
                .shippingStreetAddress(address.getStreetAddress())
                .shippingLandmark(address.getLandmark())
                .shippingCity(address.getCity())
                .shippingState(address.getState())
                .shippingPostalCode(address.getPostalCode())
                .shippingCountry(address.getCountry())

                .subtotal(pricing.subtotal())
                .discountAmount(pricing.discountAmount())
                .shippingCharge(pricing.shippingCharge())
                .taxAmount(TAX_AMOUNT)
                .totalAmount(pricing.totalAmount())
                .currency(pricing.currency())

                .items(new ArrayList<>())
                .build();

        for (PricedCartItem pricedItem : pricing.items()) {

            CartItem cartItem = pricedItem.cartItem();

            ProductVariantEntity variant = pricedItem.variant();

            Long inventoryItemId = inventoryAllocations.get(variant.getId());

            if (inventoryItemId == null) {
                throw new OrderValidationException(
                        "Inventory allocation missing for product variant: "
                                + variant.getId()
                );
            }

            OrderItemEntity orderItem = OrderItemEntity.builder()
                    .product(cartItem.getProduct())
                    .productVariant(variant)
                    .inventoryItemId(inventoryItemId)
                    .productName(getProductName(cartItem))
                    .sku(variant.getSku())
                    .quantity(cartItem.getQuantity())
                    .price(pricedItem.unitSellingPrice())
                    .unitMrp(pricedItem.unitMrp())
                    .unitSellingPrice(pricedItem.unitSellingPrice())
                    .discountAmount(pricedItem.discountAmount())
                    .lineTotal(pricedItem.lineTotal())
                    .build();

            order.addItem(orderItem);
        }

        OrderEntity savedOrder = orderRepository.save(order);

        cart.clearItems();

        return mapToResponse(savedOrder);
    }

    // =========================================================
    // CUSTOMER - GET ORDER BY ID
    // =========================================================

    @Override
    public OrderResponseDTO getOrderById(
            String userIdentifier,
            Long orderId
    ) {

        validateUserIdentifier(userIdentifier);
        validateId(orderId);

        User user = getUser(userIdentifier);

        OrderEntity order = orderRepository
                .findByIdAndUser(orderId, user)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order not found")
                );

        return mapToResponse(order);
    }

    // =========================================================
    // CUSTOMER - GET ORDER BY NUMBER
    // =========================================================

    @Override
    public OrderResponseDTO getOrderByNumber(
            String userIdentifier,
            String orderNumber
    ) {

        validateUserIdentifier(userIdentifier);

        if (orderNumber == null || orderNumber.isBlank()) {
            throw new OrderValidationException(
                    "Order number is required"
            );
        }

        User user = getUser(userIdentifier);

        OrderEntity order = orderRepository
                .findByOrderNumber(orderNumber)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order not found")
                );

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser().getId().equals(user.getId())) {

            throw new OrderNotFoundException("Order not found");
        }

        return mapToResponse(order);
    }

    // =========================================================
    // CUSTOMER - MY ORDERS
    // =========================================================

    @Override
    public Page<OrderResponseDTO> getMyOrders(
            String userIdentifier,
            Pageable pageable
    ) {

        validateUserIdentifier(userIdentifier);

        User user = getUser(userIdentifier);

        return orderRepository
                .findByUser(user, pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // CUSTOMER - MY ORDERS BY STATUS
    // =========================================================

    @Override
    public Page<OrderResponseDTO> getMyOrdersByStatus(
            String userIdentifier,
            OrderStatus status,
            Pageable pageable
    ) {

        validateUserIdentifier(userIdentifier);

        if (status == null) {
            throw new InvalidOrderStatusException(
                    "Order status is required"
            );
        }

        User user = getUser(userIdentifier);

        return orderRepository
                .findByUserAndStatus(user, status, pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // CUSTOMER - CANCEL ORDER
    // =========================================================

    @Override
    @Transactional
    public OrderResponseDTO cancelOrder(
            String userIdentifier,
            Long orderId
    ) {

        validateUserIdentifier(userIdentifier);
        validateId(orderId);

        User user = getUser(userIdentifier);

        OrderEntity order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order not found")
                );

        if (order.getUser() == null
                || order.getUser().getId() == null
                || !order.getUser().getId().equals(user.getId())) {

            throw new OrderNotFoundException("Order not found");
        }

        if (!isCancellable(order.getStatus())) {
            throw new OrderCancellationException(
                    "Order cannot be cancelled in status: "
                            + order.getStatus()
            );
        }

        releaseReservedInventory(order);

        order.setStatus(OrderStatus.CANCELLED);

        OrderEntity savedCancelled = orderRepository.save(order);
        if (sellerEarningService != null
                && order.getPaymentMethod() == PaymentMethod.ONLINE
                && order.getPaymentStatus() == PaymentStatus.PAID) {
            try {
                sellerEarningService.markEarningsRefunded(savedCancelled);
            } catch (RuntimeException ignored) {
                // Keep cancellation resilient if earnings were not yet recorded or already paid.
            }
        }

        return mapToResponse(savedCancelled);
    }

    // =========================================================
    // SYSTEM - EXPIRE PENDING ORDERS
    // =========================================================

    @Override
    @Transactional
    public void expirePendingOrders() {

        LocalDateTime now = LocalDateTime.now();

        List<OrderEntity> expiredOrders = orderRepository
                .findByStatusAndPaymentExpiresAtBefore(
                        OrderStatus.PENDING,
                        now
                );

        for (OrderEntity candidate : expiredOrders) {

            if (candidate.getId() == null) {
                continue;
            }

            OrderEntity order = orderRepository
                    .findByIdForUpdate(candidate.getId())
                    .orElse(null);

            if (order == null) {
                continue;
            }

            if (order.getStatus() != OrderStatus.PENDING) {
                continue;
            }

            if (order.getPaymentExpiresAt() == null
                    || order.getPaymentExpiresAt().isAfter(now)) {
                continue;
            }

            releaseReservedInventory(order);

            order.setPaymentStatus(PaymentStatus.FAILED);
            order.setStatus(OrderStatus.CANCELLED);

            orderRepository.save(order);

            if (paymentTransactionRepository != null) {
                paymentTransactionRepository.findByOrderForUpdate(order).ifPresent(tx -> {
                    if (tx.getStatus() == PaymentStatusEnum.CREATED) {
                        tx.setStatus(PaymentStatusEnum.EXPIRED);
                        tx.setFailureReason("Order expired before payment completion");
                        paymentTransactionRepository.save(tx);
                    }
                });
            }
        }
    }

    // =========================================================
    // ADMIN - GET ORDER
    // =========================================================

    @Override
    public OrderResponseDTO getOrderByIdForAdmin(Long orderId) {

        validateId(orderId);

        OrderEntity order = orderRepository
                .findById(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order not found")
                );

        return mapToResponse(order);
    }

    // =========================================================
    // ADMIN - GET ALL ORDERS
    // =========================================================

    @Override
    public Page<OrderResponseDTO> getAllOrdersForAdmin(
            Pageable pageable
    ) {

        return orderRepository
                .findAll(pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // ADMIN - GET ORDERS BY STATUS
    // =========================================================

    @Override
    public Page<OrderResponseDTO> getOrdersByStatusForAdmin(
            OrderStatus status,
            Pageable pageable
    ) {

        if (status == null) {
            throw new InvalidOrderStatusException(
                    "Order status is required"
            );
        }

        return orderRepository
                .findByStatus(status, pageable)
                .map(this::mapToResponse);
    }

    // =========================================================
    // ADMIN - UPDATE STATUS
    // =========================================================

    @Override
    @Transactional
    public OrderResponseDTO updateOrderStatus(
            Long orderId,
            OrderStatus newStatus
    ) {

        validateId(orderId);

        if (newStatus == null) {
            throw new InvalidOrderStatusException(
                    "Order status is required"
            );
        }

        OrderEntity order = orderRepository
                .findByIdForUpdate(orderId)
                .orElseThrow(() ->
                        new OrderNotFoundException("Order not found")
                );

        OrderStatus currentStatus = order.getStatus();

        validateStatusTransition(currentStatus, newStatus);

        if (newStatus == OrderStatus.CANCELLED) {

            releaseReservedInventory(order);

            if (order.getPaymentMethod() == PaymentMethod.ONLINE
                    && order.getPaymentStatus() == PaymentStatus.PENDING) {

                order.setPaymentStatus(PaymentStatus.FAILED);
            } else if (sellerEarningService != null
                    && order.getPaymentMethod() == PaymentMethod.ONLINE
                    && order.getPaymentStatus() == PaymentStatus.PAID) {
                try {
                    sellerEarningService.markEarningsRefunded(order);
                } catch (RuntimeException ignored) {
                    // Keep admin cancellation resilient when earnings are absent/paid.
                }
            }
        }

        if (newStatus == OrderStatus.DELIVERED) {

            deductReservedInventory(order);

            if (order.getPaymentMethod() == PaymentMethod.COD
                    && order.getPaymentStatus() == PaymentStatus.PENDING) {

                order.setPaymentStatus(PaymentStatus.PAID);
                if (sellerEarningService != null) {
                    sellerEarningService.createEarningsForOrder(order);
                }
            }
        }

        if (newStatus == OrderStatus.RETURNED) {
            restoreReturnedInventory(order);
        }

        order.setStatus(newStatus);

        return mapToResponse(orderRepository.save(order));
    }

    // =========================================================
    // OPTIMIZED PRICING - BATCH FETCH
    // =========================================================

    private PricingResult calculatePricing(Cart cart) {

        LocalDateTime now = LocalDateTime.now();

        /*
         * Step 1:
         * Validate cart lines and collect unique variant IDs.
         */

        Set<Long> variantIds = new LinkedHashSet<>();

        for (CartItem cartItem : cart.getItems()) {

            if (cartItem == null
                    || cartItem.getProductVariant() == null
                    || cartItem.getProductVariant().getId() == null) {

                throw new OrderValidationException(
                        "Cart contains invalid product variant"
                );
            }

            if (cartItem.getQuantity() == null
                    || cartItem.getQuantity() <= 0) {

                throw new OrderValidationException(
                        "Cart item quantity must be greater than zero"
                );
            }

            variantIds.add(
                    cartItem.getProductVariant().getId()
            );
        }

        /*
         * Step 2:
         * Fetch all active variants in one repository call.
         */

        List<ProductVariantEntity> variants =
                productVariantRepository.findByIdInAndStatus(
                        variantIds,
                        ProductVariantStatus.ACTIVE
                );

        Map<Long, ProductVariantEntity> variantMap =
                new HashMap<>();

        for (ProductVariantEntity variant : variants) {
            variantMap.put(variant.getId(), variant);
        }

        /*
         * Step 3:
         * Fetch all prices in one repository call.
         */

        List<ProductVariantPriceEntity> prices =
                productVariantPriceRepository
                        .findByProductVariantIdIn(variantIds);

        Map<Long, ProductVariantPriceEntity> priceMap =
                new HashMap<>();

        for (ProductVariantPriceEntity price : prices) {

            Long variantId = price.getProductVariant().getId();

            priceMap.putIfAbsent(variantId, price);
        }

        /*
         * Step 4:
         * Fetch all currently active discounts in one query.
         *
         * Repository ordering:
         * startAt DESC
         *
         * putIfAbsent ensures the latest applicable discount
         * is selected for each variant.
         */

        List<ProductVariantDiscountEntity> discounts =
                productVariantDiscountRepository
                        .findCurrentDiscounts(variantIds, now);

        Map<Long, ProductVariantDiscountEntity> discountMap =
                new HashMap<>();

        for (ProductVariantDiscountEntity discount : discounts) {

            Long variantId =
                    discount.getProductVariant().getId();

            discountMap.putIfAbsent(variantId, discount);
        }

        /*
         * Step 5:
         * Calculate individual cart line pricing.
         *
         * Original cart item order is preserved.
         */

        List<PricedCartItem> pricedItems =
                new ArrayList<>();

        BigDecimal subtotal = ZERO;
        BigDecimal totalDiscount = ZERO;

        String currency = null;

        for (CartItem cartItem : cart.getItems()) {

            Long variantId =
                    cartItem.getProductVariant().getId();

            ProductVariantEntity variant =
                    variantMap.get(variantId);

            if (variant == null) {
                throw new OrderValidationException(
                        "Active product variant not found: "
                                + variantId
                );
            }

            ProductVariantPriceEntity price =
                    priceMap.get(variantId);

            if (price == null) {
                throw new OrderValidationException(
                        "Price not found for product variant: "
                                + variantId
                );
            }

            validatePrice(price);

            if (currency == null) {

                currency = price.getCurrency();

            } else if (!currency.equalsIgnoreCase(
                    price.getCurrency()
            )) {

                throw new OrderValidationException(
                        "Multiple currencies are not supported in one order"
                );
            }

            BigDecimal mrp = money(price.getMrp());

            BigDecimal sellingPrice =
                    money(price.getSellingPrice());

            Integer quantity = cartItem.getQuantity();

            BigDecimal quantityDecimal =
                    BigDecimal.valueOf(quantity);

            BigDecimal lineSubtotal =
                    money(
                            sellingPrice.multiply(quantityDecimal)
                    );

            BigDecimal discountPerUnit =
                    calculateDiscount(
                            discountMap.get(variantId),
                            sellingPrice
                    );

            BigDecimal lineDiscount =
                    money(
                            discountPerUnit.multiply(quantityDecimal)
                    );

            BigDecimal lineTotal =
                    money(lineSubtotal.subtract(lineDiscount));

            if (lineTotal.compareTo(ZERO) < 0) {
                throw new OrderValidationException(
                        "Calculated line total cannot be negative"
                );
            }

            subtotal =
                    money(subtotal.add(lineSubtotal));

            totalDiscount =
                    money(totalDiscount.add(lineDiscount));

            pricedItems.add(
                    new PricedCartItem(
                            cartItem,
                            variant,
                            mrp,
                            sellingPrice,
                            lineDiscount,
                            lineTotal
                    )
            );
        }

        if (currency == null || currency.isBlank()) {
            throw new OrderValidationException(
                    "Order currency is missing"
            );
        }

        /*
         * Delivery fee is calculated on discounted subtotal.
         */

        BigDecimal discountedSubtotal =
                money(subtotal.subtract(totalDiscount));

        BigDecimal shippingCharge =
                money(
                        deliveryService.calculateDeliveryFee(
                                discountedSubtotal
                        )
                );

        BigDecimal totalAmount =
                money(
                        discountedSubtotal
                                .add(shippingCharge)
                                .add(TAX_AMOUNT)
                );

        if (totalAmount.compareTo(ZERO) <= 0) {
            throw new OrderValidationException(
                    "Order total must be greater than zero"
            );
        }

        return new PricingResult(
                pricedItems,
                subtotal,
                totalDiscount,
                shippingCharge,
                totalAmount,
                currency.toUpperCase()
        );
    }

    // =========================================================
    // DISCOUNT - NO DATABASE CALL HERE
    // =========================================================

    private BigDecimal calculateDiscount(
            ProductVariantDiscountEntity discount,
            BigDecimal sellingPrice
    ) {

        if (discount == null) {
            return ZERO;
        }

        if (discount.getDiscountValue() == null) {
            throw new OrderValidationException(
                    "Discount value is missing"
            );
        }

        BigDecimal discountAmount;

        if (discount.getDiscountType() == DiscountType.PERCENTAGE) {

            discountAmount =
                    sellingPrice
                            .multiply(discount.getDiscountValue())
                            .divide(
                                    BigDecimal.valueOf(100),
                                    MONEY_SCALE,
                                    RoundingMode.HALF_UP
                            );

        } else if (discount.getDiscountType()
                == DiscountType.FIXED_AMOUNT) {

            discountAmount = discount.getDiscountValue();

        } else {

            throw new OrderValidationException(
                    "Unsupported discount type"
            );
        }

        discountAmount = money(discountAmount);

        if (discountAmount.compareTo(sellingPrice) > 0) {
            discountAmount = sellingPrice;
        }

        if (discountAmount.compareTo(ZERO) < 0) {
            throw new OrderValidationException(
                    "Discount cannot be negative"
            );
        }

        return discountAmount;
    }

    // =========================================================
    // PRICE VALIDATION
    // =========================================================

    private void validatePrice(ProductVariantPriceEntity price) {

        if (price == null) {
            throw new OrderValidationException(
                    "Product price is required"
            );
        }

        if (price.getMrp() == null
                || price.getSellingPrice() == null) {

            throw new OrderValidationException(
                    "Product price is incomplete"
            );
        }

        if (price.getMrp().compareTo(ZERO) < 0) {
            throw new OrderValidationException(
                    "MRP cannot be negative"
            );
        }

        if (price.getSellingPrice().compareTo(ZERO) < 0) {
            throw new OrderValidationException(
                    "Selling price cannot be negative"
            );
        }

        if (price.getSellingPrice().compareTo(price.getMrp()) > 0) {
            throw new OrderValidationException(
                    "Selling price cannot be greater than MRP"
            );
        }

        if (price.getCurrency() == null
                || price.getCurrency().isBlank()) {

            throw new OrderValidationException(
                    "Product currency is required"
            );
        }
    }

    // =========================================================
    // INVENTORY - BATCH RESERVE
    // =========================================================

    private Map<Long, Long> reserveInventory(Cart cart) {

        if (cart == null
                || cart.getItems() == null
                || cart.getItems().isEmpty()) {
            throw new OrderValidationException(
                    "Cannot reserve inventory for an empty cart"
            );
        }

        /*
         * Aggregate duplicate cart lines by variant. The total quantity
         * for each variant must fit in one InventoryItem.
         */
        Map<Long, Integer> quantitiesByVariantId = new LinkedHashMap<>();

        for (CartItem cartItem : cart.getItems()) {
            if (cartItem == null
                    || cartItem.getProductVariant() == null
                    || cartItem.getProductVariant().getId() == null) {
                throw new OrderValidationException(
                        "Cart contains invalid product variant"
                );
            }

            if (cartItem.getQuantity() == null || cartItem.getQuantity() <= 0) {
                throw new OrderValidationException(
                        "Cart contains invalid quantity"
                );
            }

            Long variantId = cartItem.getProductVariant().getId();

            try {
                quantitiesByVariantId.merge(
                        variantId,
                        cartItem.getQuantity(),
                        Math::addExact
                );
            } catch (ArithmeticException exception) {
                throw new OrderValidationException(
                        "Total cart quantity exceeds the supported limit for product variant: "
                                + variantId
                );
            }
        }

        /*
         * One service call reserves all variants.
         * Result: productVariantId -> exact inventoryItemId.
         */
        Map<Long, Long> allocations =
                inventoryService.reserveStockForOrder(quantitiesByVariantId);

        if (allocations == null
                || allocations.size() != quantitiesByVariantId.size()) {
            throw new OrderValidationException(
                    "Inventory service returned incomplete batch allocations"
            );
        }

        for (Long variantId : quantitiesByVariantId.keySet()) {
            Long inventoryItemId = allocations.get(variantId);

            if (inventoryItemId == null || inventoryItemId <= 0) {
                throw new OrderValidationException(
                        "Inventory allocation missing for product variant: "
                                + variantId
                );
            }
        }

        return allocations;
    }

    // =========================================================
    // INVENTORY - RELEASE
    // =========================================================

    private void releaseReservedInventory(OrderEntity order) {

        if (order.getItems() == null
                || order.getItems().isEmpty()) {
            return;
        }

        for (OrderItemEntity item : order.getItems()) {

            validateOrderItemForInventory(item);

            inventoryService.releaseReservedStockForOrder(
                    item.getInventoryItemId(),
                    item.getProductVariant().getId(),
                    item.getQuantity()
            );
        }
    }

    // =========================================================
    // INVENTORY - DEDUCT RESERVED
    // =========================================================

    private void deductReservedInventory(OrderEntity order) {

        if (order.getItems() == null
                || order.getItems().isEmpty()) {
            return;
        }

        for (OrderItemEntity item : order.getItems()) {

            validateOrderItemForInventory(item);

            inventoryService.deductReservedStockForOrder(
                    item.getInventoryItemId(),
                    item.getProductVariant().getId(),
                    item.getQuantity()
            );
        }
    }

    // =========================================================
    // INVENTORY - RESTORE RETURN
    // =========================================================

    private void restoreReturnedInventory(OrderEntity order) {

        if (order.getItems() == null
                || order.getItems().isEmpty()) {
            return;
        }

        for (OrderItemEntity item : order.getItems()) {

            validateOrderItemForInventory(item);

            inventoryService.restoreReturnedStockForOrder(
                    item.getInventoryItemId(),
                    item.getProductVariant().getId(),
                    item.getQuantity()
            );
        }
    }

    // =========================================================
    // INVENTORY ITEM VALIDATION
    // =========================================================

    private void validateOrderItemForInventory(
            OrderItemEntity item
    ) {

        if (item == null) {
            throw new OrderValidationException(
                    "Order contains an invalid item"
            );
        }

        if (item.getProductVariant() == null
                || item.getProductVariant().getId() == null) {

            throw new OrderValidationException(
                    "Order contains invalid product variant"
            );
        }

        if (item.getQuantity() == null
                || item.getQuantity() <= 0) {

            throw new OrderValidationException(
                    "Order contains invalid quantity"
            );
        }

        /*
         * Do not guess the inventory row for historical orders.
         * A null allocation must be backfilled explicitly.
         */
        if (item.getInventoryItemId() == null
                || item.getInventoryItemId() <= 0) {

            throw new OrderValidationException(
                    "Order item has no inventory allocation. "
                            + "Order item ID: " + item.getId()
                            + ". Backfill inventory_item_id before processing this order."
            );
        }
    }

    // =========================================================
    // ACTIVE PRODUCT VARIANT
    // =========================================================

    private ProductVariantEntity getActiveProductVariant(
            Long productVariantId
    ) {

        validateId(productVariantId);

        return productVariantRepository
                .findByIdAndStatus(
                        productVariantId,
                        ProductVariantStatus.ACTIVE
                )
                .orElseThrow(() ->
                        new OrderValidationException(
                                "Active product variant not found: "
                                        + productVariantId
                        )
                );
    }

    // =========================================================
    // CART VALIDATION
    // =========================================================

    private void validateCart(Cart cart) {

        if (cart == null) {
            throw new OrderValidationException(
                    "Cart is required"
            );
        }

        if (cart.getItems() == null
                || cart.getItems().isEmpty()) {

            throw new OrderValidationException(
                    "Cannot create order from an empty cart"
            );
        }

        for (CartItem item : cart.getItems()) {

            if (item == null) {
                throw new OrderValidationException(
                        "Cart contains an invalid item"
                );
            }

            if (item.getProductVariant() == null
                    || item.getProductVariant().getId() == null) {

                throw new OrderValidationException(
                        "Cart contains an invalid product variant"
                );
            }

            if (item.getQuantity() == null
                    || item.getQuantity() <= 0) {

                throw new OrderValidationException(
                        "Cart contains an invalid quantity"
                );
            }

            if (item.getProduct() == null) {
                throw new OrderValidationException(
                        "Cart item has no product"
                );
            }
        }
    }

    // =========================================================
    // STATUS TRANSITIONS
    // =========================================================

    private void validateStatusTransition(
            OrderStatus current,
            OrderStatus next
    ) {

        if (current == null) {
            throw new InvalidOrderStatusException(
                    "Current order status is missing"
            );
        }

        if (next == null) {
            throw new InvalidOrderStatusException(
                    "New order status is required"
            );
        }

        if (current == next) {
            throw new InvalidOrderStatusException(
                    "Order is already in status: " + current
            );
        }

        if (current == OrderStatus.CANCELLED
                || current == OrderStatus.REFUNDED
                || current == OrderStatus.RETURNED) {

            throw new InvalidOrderStatusException(
                    "Order cannot transition from: " + current
            );
        }

        boolean valid;

        switch (current) {

            case PENDING:
                valid =
                        next == OrderStatus.CONFIRMED
                                || next == OrderStatus.CANCELLED;
                break;

            case CONFIRMED:
                valid =
                        next == OrderStatus.PROCESSING
                                || next == OrderStatus.CANCELLED;
                break;

            case PROCESSING:
                valid =
                        next == OrderStatus.SHIPPED
                                || next == OrderStatus.CANCELLED;
                break;

            case SHIPPED:
                valid = next == OrderStatus.DELIVERED;
                break;

            case DELIVERED:
                valid = next == OrderStatus.RETURN_REQUESTED;
                break;

            case RETURN_REQUESTED:
                valid = next == OrderStatus.RETURN_APPROVED;
                break;

            case RETURN_APPROVED:
                valid = next == OrderStatus.RETURNED;
                break;

            default:
                valid = false;
        }

        if (!valid) {
            throw new InvalidOrderStatusException(
                    "Invalid order status transition: "
                            + current + " -> " + next
            );
        }
    }

    // =========================================================
    // CANCELLATION RULE
    // =========================================================

    private boolean isCancellable(OrderStatus status) {

        return status == OrderStatus.PENDING
                || status == OrderStatus.CONFIRMED
                || status == OrderStatus.PROCESSING;
    }

    // =========================================================
    // USER
    // =========================================================

    private User getUser(String userIdentifier) {

        validateUserIdentifier(userIdentifier);

        String identifier = userIdentifier.trim();

        try {

            Long userId = Long.valueOf(identifier);

            return userRepository
                    .findById(userId)
                    .orElseThrow(() ->
                            new OrderNotFoundException("User not found")
                    );

        } catch (NumberFormatException ignored) {
            // Backward-compatible email lookup.
        }

        return userRepository
                .findByEmailIgnoreCase(identifier)
                .orElseThrow(() ->
                        new OrderNotFoundException("User not found")
                );
    }

    // =========================================================
    // USER IDENTIFIER VALIDATION
    // =========================================================

    private void validateUserIdentifier(String userIdentifier) {

        if (userIdentifier == null || userIdentifier.isBlank()) {
            throw new OrderValidationException(
                    "Authenticated user is required"
            );
        }
    }

    // =========================================================
    // ID VALIDATION
    // =========================================================

    private void validateId(Long id) {

        if (id == null || id <= 0) {
            throw new OrderValidationException("Invalid ID");
        }
    }

    // =========================================================
    // ORDER NUMBER
    // =========================================================

    private String generateOrderNumber() {

        return "NC-"
                + System.currentTimeMillis()
                + "-"
                + UUID.randomUUID()
                .toString()
                .substring(0, 8)
                .toUpperCase();
    }

    // =========================================================
    // PRODUCT NAME
    // =========================================================

    private String getProductName(CartItem cartItem) {

        if (cartItem == null || cartItem.getProduct() == null) {
            throw new OrderValidationException(
                    "Cart item has no product"
            );
        }

        return cartItem.getProduct().getName();
    }

    // =========================================================
    // MONEY
    // =========================================================

    private BigDecimal money(BigDecimal value) {

        if (value == null) {
            return ZERO;
        }

        return value.setScale(
                MONEY_SCALE,
                RoundingMode.HALF_UP
        );
    }

    // =========================================================
    // RESPONSE
    // =========================================================

    private OrderResponseDTO mapToResponse(OrderEntity order) {

        List<OrderItemResponseDTO> itemResponses =
                new ArrayList<>();

        if (order.getItems() != null) {

            for (OrderItemEntity item : order.getItems()) {
                itemResponses.add(mapItemToResponse(item));
            }
        }

        return OrderResponseDTO.builder()
                .id(order.getId())
                .orderNumber(order.getOrderNumber())
                .status(order.getStatus())
                .paymentMethod(order.getPaymentMethod())
                .paymentStatus(order.getPaymentStatus())

                .paymentExpiresAt(order.getPaymentExpiresAt())

                .shippingFullName(order.getShippingFullName())
                .shippingPhoneNumber(order.getShippingPhoneNumber())
                .shippingStreetAddress(order.getShippingStreetAddress())
                .shippingLandmark(order.getShippingLandmark())
                .shippingCity(order.getShippingCity())
                .shippingState(order.getShippingState())
                .shippingPostalCode(order.getShippingPostalCode())
                .shippingCountry(order.getShippingCountry())

                .subtotal(order.getSubtotal())
                .discountAmount(order.getDiscountAmount())
                .shippingCharge(order.getShippingCharge())
                .taxAmount(order.getTaxAmount())
                .totalAmount(order.getTotalAmount())
                .currency(order.getCurrency())

                .items(itemResponses)

                .createdAt(order.getCreatedAt())
                .updatedAt(order.getUpdatedAt())
                .build();
    }

    // =========================================================
    // ORDER ITEM RESPONSE
    // =========================================================

    private OrderItemResponseDTO mapItemToResponse(
            OrderItemEntity item
    ) {

        if (item == null
                || item.getProductVariant() == null
                || item.getProductVariant().getId() == null) {

            throw new OrderValidationException(
                    "Order contains invalid item data"
            );
        }

        return OrderItemResponseDTO.builder()
                .id(item.getId())
                .productVariantId(
                        item.getProductVariant().getId()
                )
                .productName(item.getProductName())
                .sku(item.getSku())
                .quantity(item.getQuantity())
                .unitMrp(item.getUnitMrp())
                .unitSellingPrice(item.getUnitSellingPrice())
                .discountAmount(item.getDiscountAmount())
                .lineTotal(item.getLineTotal())
                .build();
    }

    // =========================================================
    // PRICING RESULT
    // =========================================================

    private record PricingResult(
            List<PricedCartItem> items,
            BigDecimal subtotal,
            BigDecimal discountAmount,
            BigDecimal shippingCharge,
            BigDecimal totalAmount,
            String currency
    ) {
    }

    // =========================================================
    // PRICED CART ITEM
    // =========================================================

    private record PricedCartItem(
            CartItem cartItem,
            ProductVariantEntity variant,
            BigDecimal unitMrp,
            BigDecimal unitSellingPrice,
            BigDecimal discountAmount,
            BigDecimal lineTotal
    ) {
    }
}

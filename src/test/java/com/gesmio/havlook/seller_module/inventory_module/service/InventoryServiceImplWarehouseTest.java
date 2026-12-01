package com.gesmio.havlook.seller_module.inventory_module.service;

import com.gesmio.havlook.product_module.productVariant.repository.ProductVariantRepository;
import com.gesmio.havlook.seller_module.inventory_module.dto.InventoryResponse;
import com.gesmio.havlook.seller_module.inventory_module.entity.Inventory;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryItemRepository;
import com.gesmio.havlook.seller_module.inventory_module.repository.InventoryRepository;
import com.gesmio.havlook.seller_module.seller.entity.Seller;
import com.gesmio.havlook.seller_module.seller.repository.SellerRepository;
import com.gesmio.havlook.seller_module.warehouse_module.entity.Warehouse;
import com.gesmio.havlook.seller_module.warehouse_module.repository.WarehouseRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("InventoryServiceImpl Warehouse Query Tests")
class InventoryServiceImplWarehouseTest {

    @InjectMocks
    private InventoryServiceImpl inventoryService;

    @Mock private InventoryRepository inventoryRepository;
    @Mock private InventoryItemRepository inventoryItemRepository;
    @Mock private WarehouseRepository warehouseRepository;
    @Mock private SellerRepository sellerRepository;
    @Mock private ProductVariantRepository productVariantRepository;

    @Test
    @DisplayName("getInventoryByWarehouse uses JOIN FETCH paginated query and clamps size <= 100")
    void getInventoryByWarehouse_shouldUsePaginatedJoinFetchAndClampSize() {
        Seller seller = new Seller();
        seller.setId(7L);

        Warehouse warehouse = new Warehouse();
        warehouse.setId(1L);
        warehouse.setWarehouseName("Main Warehouse");

        Inventory inventory = new Inventory();
        inventory.setId(10L);
        inventory.setWarehouse(warehouse);

        when(sellerRepository.findByUserId(3L)).thenReturn(Optional.of(seller));
        when(warehouseRepository.findByIdAndSeller(1L, seller)).thenReturn(Optional.of(warehouse));
        when(inventoryRepository.findByWarehouse(warehouse)).thenReturn(Optional.of(inventory));

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        when(inventoryItemRepository.findByInventoryIdWithVariant(eq(10L), pageableCaptor.capture()))
                .thenReturn(List.of());

        InventoryResponse response = inventoryService.getInventoryByWarehouse(3L, 1L, -1, 5000);

        Pageable captured = pageableCaptor.getValue();
        assertThat(captured.getPageNumber()).isEqualTo(0);
        assertThat(captured.getPageSize()).isEqualTo(100);
        assertThat(response.getWarehouseId()).isEqualTo(1L);
        verify(inventoryItemRepository, never()).findByInventoryId(10L);
    }
}

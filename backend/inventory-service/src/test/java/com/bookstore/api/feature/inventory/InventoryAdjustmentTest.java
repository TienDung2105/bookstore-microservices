package com.bookstore.api.feature.inventory;
import org.junit.jupiter.api.Test;
import com.bookstore.api.common.ApiException;
import com.bookstore.api.feature.inventory.InventoryDtos.UpdateInventoryRequest;
import static org.assertj.core.api.Assertions.*;
class InventoryAdjustmentTest {
 @Test void rejectsNegativeAvailableStock() {
  assertThatThrownBy(()->InventoryService.nextStock(4,new UpdateInventoryRequest(null,-100,null,null,null))).isInstanceOf(ApiException.class);
 }
 @Test void rejectsIntegerOverflow() {
  assertThatThrownBy(()->InventoryService.nextStock(4,new UpdateInventoryRequest(null,Integer.MAX_VALUE,null,null,null))).isInstanceOf(ApiException.class);
 }
 @Test void supportsAbsoluteAndRelativeUpdates() {
  assertThat(InventoryService.nextStock(4,new UpdateInventoryRequest(2,null,null,null,null))).isEqualTo(2);
  assertThat(InventoryService.nextStock(4,new UpdateInventoryRequest(null,-1,null,null,null))).isEqualTo(3);
 }
}

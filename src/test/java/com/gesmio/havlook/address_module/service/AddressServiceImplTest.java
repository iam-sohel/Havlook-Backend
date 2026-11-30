package com.gesmio.havlook.address_module.service;

import com.gesmio.havlook.address_module.exception.AddressNotFoundException;
import com.gesmio.havlook.address_module.exception.CustomerProfileNotFoundException;
import com.gesmio.havlook.address_module.repository.AddressRepository;
import com.gesmio.havlook.customer_module.entity.Customer;
import com.gesmio.havlook.customer_module.repository.CustomerRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("AddressServiceImpl Unit Tests")
class AddressServiceImplTest {

    @InjectMocks
    private AddressServiceImpl addressService;

    @Mock
    private AddressRepository addressRepository;

    @Mock
    private CustomerRepository customerRepository;

    @Test
    @DisplayName("getAddressById should throw AddressNotFoundException instead of RuntimeException")
    void getAddressById_missing_shouldThrowAddressNotFoundException() {
        Customer customer = new Customer();
        when(customerRepository.findByUserId(15L)).thenReturn(Optional.of(customer));
        when(addressRepository.findByIdAndCustomer(99999999L, customer)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.getAddressById(15L, 99999999L))
                .isInstanceOf(AddressNotFoundException.class)
                .hasMessage("Address not found");
    }

    @Test
    @DisplayName("getAddressById should throw CustomerProfileNotFoundException when customer absent")
    void getAddressById_missingCustomer_shouldThrowCustomerProfileNotFoundException() {
        when(customerRepository.findByUserId(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> addressService.getAddressById(99L, 1L))
                .isInstanceOf(CustomerProfileNotFoundException.class);
    }
}

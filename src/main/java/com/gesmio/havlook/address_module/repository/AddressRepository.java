
package com.gesmio.havlook.address_module.repository;

import com.gesmio.havlook.address_module.entity.Address;
import com.gesmio.havlook.customer_module.entity.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AddressRepository extends JpaRepository<Address, Long> {

    void deleteByCustomer(Customer customer);
    // =========================================================
    // GET CUSTOMER ADDRESSES
    // =========================================================

    List<Address> findByCustomerOrderByIsDefaultDescCreatedAtDesc(
            Customer customer
    );

    // =========================================================
    // GET ADDRESS BY ID AND CUSTOMER
    // =========================================================

    Optional<Address> findByIdAndCustomer(
            Long id,
            Customer customer
    );

    // =========================================================
    // RESET DEFAULT ADDRESS
    // =========================================================

    @Modifying
    @Query("""
            UPDATE Address a
            SET a.isDefault = false
            WHERE a.customer = :customer
            """)
    void resetDefaultAddressForCustomer(
            @Param("customer") Customer customer
    );

    // =========================================================
    // CHECK DUPLICATE CUSTOMER ADDRESS
    // =========================================================

    @Query("""
            SELECT CASE WHEN COUNT(a) > 0 THEN true ELSE false END
            FROM Address a
            WHERE a.customer = :customer

            AND LOWER(TRIM(COALESCE(a.fullName, ''))) =
                LOWER(TRIM(COALESCE(:fullName, '')))

            AND COALESCE(a.phoneNumber, '') =
                COALESCE(:phoneNumber, '')

            AND LOWER(TRIM(COALESCE(a.streetAddress, ''))) =
                LOWER(TRIM(COALESCE(:streetAddress, '')))

            AND LOWER(TRIM(COALESCE(a.city, ''))) =
                LOWER(TRIM(COALESCE(:city, '')))

            AND LOWER(TRIM(COALESCE(a.state, ''))) =
                LOWER(TRIM(COALESCE(:state, '')))

            AND COALESCE(a.postalCode, '') =
                COALESCE(:postalCode, '')

            AND LOWER(TRIM(COALESCE(a.country, ''))) =
                LOWER(TRIM(COALESCE(:country, '')))

            AND (:excludeAddressId IS NULL OR a.id <> :excludeAddressId)
            """)
    boolean existsByCustomerAndFullNameAndPhoneNumberAndStreetAddressAndCityAndStateAndPostalCodeAndCountry(
            Customer customer,
            String fullName,
            String phoneNumber,
            String streetAddress,
            String city,
            String state,
            String postalCode,
            String country
    );
}

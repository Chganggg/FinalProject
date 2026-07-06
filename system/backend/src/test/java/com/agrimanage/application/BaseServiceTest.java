package com.agrimanage.application;

import com.agrimanage.infrastructure.persistence.entity.*;
import com.agrimanage.infrastructure.persistence.repository.*;
import com.agrimanage.infrastructure.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@SpringBootTest
@ActiveProfiles("h2")
public abstract class BaseServiceTest {

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected JwtTokenProvider jwtTokenProvider;

    @Autowired
    protected UserRepository userRepository;

    @Autowired
    protected RoleRepository roleRepository;

    @Autowired
    protected ProductRepository productRepository;

    @Autowired
    protected CustomerRepository customerRepository;

    @Autowired
    protected CustomerCreditProfileRepository creditProfileRepository;

    @Autowired
    protected SupplierRepository supplierRepository;

    @Autowired
    protected WarehouseRepository warehouseRepository;

    @Autowired
    protected WarehouseLocationRepository locationRepository;

    @Autowired
    protected InventoryBatchRepository batchRepository;

    @Autowired
    protected InventoryInboundRepository inboundRepository;

    @Autowired
    protected InventoryInboundItemRepository inboundItemRepository;

    @Autowired
    protected SalesOrderRepository salesOrderRepository;

    @Autowired
    protected AccountsReceivableRepository accountsReceivableRepository;

    @Autowired
    protected SupplierQualificationRepository qualificationRepository;

    protected UserEntity testUser;
    protected ProductEntity testProduct;
    protected CustomerEntity testCustomer;
    protected CustomerCreditProfileEntity testCreditProfile;
    protected SupplierEntity testSupplier;
    protected WarehouseEntity testWarehouse;
    protected WarehouseLocationEntity testLocation;

    @BeforeEach
    void baseSetUp() {
        String suffix = UUID.randomUUID().toString().substring(0, 8);

        // Create test user
        testUser = new UserEntity();
        testUser.setUsername("testuser-" + suffix);
        testUser.setPassword(passwordEncoder.encode("password"));
        testUser.setRealName("测试用户");
        testUser.setDepartment("测试部");
        testUser.setEnabled(true);
        testUser.setCreatedAt(LocalDateTime.now());
        testUser = userRepository.save(testUser);

        // Create test product
        testProduct = new ProductEntity();
        testProduct.setName("复合肥-测试");
        testProduct.setCode("TEST-NPK-" + suffix);
        testProduct.setCategory("FERTILIZER");
        testProduct.setSpecification("50kg/袋");
        testProduct.setUnit("袋");
        testProduct.setToxicityLevel("NONE");
        testProduct.setMoistureThreshold(new BigDecimal("12.00"));
        testProduct.setDefaultPrice(new BigDecimal("180.00"));
        testProduct.setTaxRate(new BigDecimal("0.09"));
        testProduct.setIsActive(true);
        testProduct.setCreatedAt(LocalDateTime.now());
        testProduct = productRepository.save(testProduct);

        // Create test customer
        testCustomer = new CustomerEntity();
        testCustomer.setName("测试客户");
        testCustomer.setContactPerson("张三");
        testCustomer.setPhone("139" + suffix.replaceAll("[^0-9]", "0").substring(0, 8));
        testCustomer.setAddress("测试地址");
        testCustomer.setCustomerType("INDIVIDUAL");
        testCustomer.setCreatedAt(LocalDateTime.now());
        testCustomer = customerRepository.save(testCustomer);

        // Create credit profile
        testCreditProfile = new CustomerCreditProfileEntity();
        testCreditProfile.setCustomerId(testCustomer.getId());
        testCreditProfile.setCreditLimit(new BigDecimal("100000.00"));
        testCreditProfile.setAvailableCredit(new BigDecimal("100000.00"));
        testCreditProfile.setUsedCredit(BigDecimal.ZERO);
        testCreditProfile.setCreditDays(60);
        testCreditProfile.setStatus("NORMAL");
        testCreditProfile.setWarningThreshold(80);
        testCreditProfile.setCreatedAt(LocalDateTime.now());
        testCreditProfile = creditProfileRepository.save(testCreditProfile);

        // Create test supplier
        testSupplier = new SupplierEntity();
        testSupplier.setName("测试供应商");
        testSupplier.setContactPerson("李四");
        testSupplier.setPhone("138" + suffix.replaceAll("[^0-9]", "1").substring(0, 8));
        testSupplier.setIsActive(true);
        testSupplier.setCreatedAt(LocalDateTime.now());
        testSupplier = supplierRepository.save(testSupplier);

        // Create test warehouse
        testWarehouse = new WarehouseEntity();
        testWarehouse.setName("主仓库");
        testWarehouse.setCode("WH-" + suffix);
        testWarehouse.setAddress("测试仓库地址");
        testWarehouse = warehouseRepository.save(testWarehouse);

        // Create test location
        testLocation = new WarehouseLocationEntity();
        testLocation.setWarehouseId(testWarehouse.getId());
        testLocation.setLocationCode("A-01-01");
        testLocation.setLocationType("NORMAL");
        testLocation.setAllowedToxicityLevel("NONE");
        testLocation.setCapacity(new BigDecimal("10000.00"));
        testLocation.setCurrentOccupancy(BigDecimal.ZERO);
        testLocation.setIsActive(true);
        testLocation.setCreatedAt(LocalDateTime.now());
        testLocation = locationRepository.save(testLocation);
    }

    protected String generateTestToken() {
        return jwtTokenProvider.generateToken(testUser.getUsername(), List.of("ROLE_ADMIN"));
    }

    protected InventoryBatchEntity createTestBatch(String batchNo, BigDecimal quantity, LocalDate expiryDate) {
        InventoryBatchEntity batch = new InventoryBatchEntity();
        batch.setProductId(testProduct.getId());
        batch.setWarehouseId(testWarehouse.getId());
        batch.setLocationId(testLocation.getId());
        batch.setBatchNo(batchNo);
        batch.setProductionDate(LocalDate.now().minusDays(30));
        batch.setExpiryDate(expiryDate);
        batch.setQuantity(quantity);
        batch.setAvailableQuantity(quantity);
        batch.setLockedQuantity(BigDecimal.ZERO);
        batch.setMoistureContent(new BigDecimal("8.00"));
        batch.setToxicityLevel("NONE");
        batch.setSupplierId(testSupplier.getId());
        batch.setUnitPrice(new BigDecimal("180.00"));
        batch.setInspectionStatus("PASSED");
        batch.setStatus("NORMAL");
        batch.setCreatedAt(LocalDateTime.now());
        return batchRepository.save(batch);
    }
}

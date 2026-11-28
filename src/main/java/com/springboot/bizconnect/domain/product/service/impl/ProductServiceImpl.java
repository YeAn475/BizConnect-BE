package com.springboot.bizconnect.domain.product.service.impl;

import com.springboot.bizconnect.common.CompanyUtils;
import com.springboot.bizconnect.common.RoleUtils;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.image.CloudinaryService;
import com.springboot.bizconnect.domain.product.dto.create.CreateProductRequestDto;
import com.springboot.bizconnect.domain.product.dto.create.CreateProductResponseDto;
import com.springboot.bizconnect.domain.product.dto.detail.ProductDetailRequestDto;
import com.springboot.bizconnect.domain.product.dto.detail.ProductDetailResponseDto;
import com.springboot.bizconnect.domain.product.dto.image.ProductImageResponseDto;
import com.springboot.bizconnect.domain.product.dto.list.ProductListRequestDto;
import com.springboot.bizconnect.domain.product.dto.list.ProductListResponseDto;
import com.springboot.bizconnect.domain.product.dto.update.UpdateProductRequestDto;
import com.springboot.bizconnect.domain.product.repository.CategoryRepository;
import com.springboot.bizconnect.domain.product.repository.ManufacturerRepository;
import com.springboot.bizconnect.domain.product.repository.ProductRepository;
import com.springboot.bizconnect.domain.product.repository.ProductStatusRepository;
import com.springboot.bizconnect.domain.product.repository.UnitRepository;
import com.springboot.bizconnect.domain.product.service.ProductService;
import com.springboot.bizconnect.domain.user.repository.UserRepository;
import com.springboot.bizconnect.entity.Category;
import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.Manufacturer;
import com.springboot.bizconnect.entity.Product;
import com.springboot.bizconnect.entity.ProductStatus;
import com.springboot.bizconnect.entity.Unit;
import com.springboot.bizconnect.entity.User;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;

@Service
@Transactional
@RequiredArgsConstructor
public class ProductServiceImpl implements ProductService {
    private final UserRepository userRepository;
    private final UnitRepository unitRepository;
    private final CategoryRepository categoryRepository;
    private final ManufacturerRepository manufacturerRepository;
    private final ProductStatusRepository productStatusRepository;
    private final ProductRepository productRepository;
    private final CloudinaryService cloudinaryService;

    @Override
    public CreateProductResponseDto createProduct(CustomUserDetails userDetails, CreateProductRequestDto requestDto, MultipartFile image) {
        // 권한 체크
        User user = userRepository.findById(userDetails.getUser().getUserNo())
                .orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));

        // 상품 등록은 공급사의 회사관리자가 자기 회사 상품만
        if (!RoleUtils.hasRole(user, RoleUtils.COMPANY_ADMIN)) {
            throw new RuntimeException("상품 등록은 회사관리자만 할 수 있습니다.");
        }
        CompanyUtils.requireAffiliated(user);

        // 상품은 항상 로그인한 사용자의 회사로 등록
        // (기존: 요청의 companyName으로 회사를 찾아서 다른 회사 이름으로도 상품을 등록할 수 있었음)
		Company company = user.getCompany();

        // 이름으로 각 마스터 데이터 조회

        Unit unit = unitRepository.findByName(requestDto.getUnit())
                .orElseThrow(() -> new RuntimeException("존재하지 않는 단위입니다: " + requestDto.getUnit()));

        Category category = categoryRepository.findByName(requestDto.getCategory())
                .orElseThrow(() -> new RuntimeException("존재하지 않는 카테고리입니다: " + requestDto.getCategory()));

        Manufacturer manufacturer = manufacturerRepository.findByName(requestDto.getManufacturer())
                .orElseThrow(() -> new RuntimeException("존재하지 않는 제조사입니다: " + requestDto.getManufacturer()));

        ProductStatus productStatus = productStatusRepository.findByName(requestDto.getProductStatus())
                .orElseThrow(() -> new RuntimeException("존재하지 않는 상품 상태입니다: " + requestDto.getProductStatus()));

        // 상품 등록
        Product product = Product.builder()
				.company(company)
                .unit(unit)
                .category(category)
                .manufacturer(manufacturer)
                .productStatus(productStatus)
                .name(requestDto.getName())
                .content(requestDto.getContent())
                .price(requestDto.getPrice())
                .imageUrl(requestDto.getImageUrl())
                .build();

        productRepository.save(product);

        // 등록과 동시에 이미지가 첨부되었으면 Cloudinary에 업로드 후 바로 반영
        if (image != null && !image.isEmpty()) {
            String imageUrl = cloudinaryService.upload(image, "product");
            product.setImageUrl(imageUrl);
        }

        return new CreateProductResponseDto(
                requestDto.getName() + " 상품이 등록 완료되었습니다.",
                product.getProductNo(),
                product.getImageUrl()
        );
    }

	@Override
	public List<ProductListResponseDto> getProductList(CustomUserDetails userDetails, ProductListRequestDto requestDto) {
		PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());
		User user = findUser(userDetails);

		// 기존: findAll → 다른 회사 상품과 삭제된 상품까지 전부 보였음
		return productRepository.findByCompany_CompanyNoAndIsDeletedFalseOrderByProductNoDesc(
						user.getCompany().getCompanyNo(), pageRequest)
				.map(product -> ProductListResponseDto.builder()
						.productNo(product.getProductNo())
						.name(product.getName())
						.imageUrl(product.getImageUrl()).build())
				.getContent();
	}

	@Override
	public ProductDetailResponseDto ProductDetail(ProductDetailRequestDto requestDto) {
		Product product = productRepository.findByProductNoAndIsDeletedFalse(requestDto.getProductNo())
				.orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다."));

		return toDetail(product);
	}

	private ProductDetailResponseDto toDetail(Product product) {
		return ProductDetailResponseDto.builder()
				.productNo(product.getProductNo())
				.unitName(product.getUnit().getName())
				.categoryName(product.getCategory().getName())
				.manufacturerName(product.getManufacturer().getName())
				.productStatusName(product.getProductStatus().getName())
				.name(product.getName())
				.content(product.getContent())
				.price(product.getPrice())
				.imageUrl(product.getImageUrl())
				.createdAt(product.getCreatedAt())
				.updatedAt(product.getUpdatedAt())
				.build();
				
	}

	@Override
	@Transactional
	public ProductImageResponseDto uploadProductImage(CustomUserDetails userDetails, Long productNo, MultipartFile image) {
		// 1. 상품 존재 + 수정 권한 확인 (기존에는 아무나 다른 회사 상품 이미지를 바꿀 수 있었음)
	    Product product = findEditableProduct(findUser(userDetails), productNo);

	    // 2. 기존 이미지가 있으면 Cloudinary에서 삭제
	    if (product.getImageUrl() != null && !product.getImageUrl().isEmpty()) {
	        cloudinaryService.delete(product.getImageUrl());
	    }

	    // 3. 새 이미지 업로드 (폴더명을 "product"로 지정)
	    String imageUrl = cloudinaryService.upload(image, "product");

	    // 4. DB에 URL 저장 (Dirty Checking으로 자동 업데이트)
	    product.setImageUrl(imageUrl);

	    return ProductImageResponseDto.builder()
	            .message("상품 이미지가 성공적으로 등록되었습니다.")
	            .url(imageUrl)
	            .build();
	}

	// ==================== 상품 수정 · 삭제 ====================

	@Override
	@Transactional
	public ProductDetailResponseDto updateProduct(CustomUserDetails userDetails, Long productNo, UpdateProductRequestDto requestDto) {
		Product product = findEditableProduct(findUser(userDetails), productNo);

		product.setName(requestDto.getName().trim());
		product.setUnit(unitRepository.findByName(requestDto.getUnit())
				.orElseThrow(() -> new RuntimeException("존재하지 않는 단위입니다: " + requestDto.getUnit())));
		product.setCategory(categoryRepository.findByName(requestDto.getCategory())
				.orElseThrow(() -> new RuntimeException("존재하지 않는 카테고리입니다: " + requestDto.getCategory())));
		product.setManufacturer(manufacturerRepository.findByName(requestDto.getManufacturer())
				.orElseThrow(() -> new RuntimeException("존재하지 않는 제조사입니다: " + requestDto.getManufacturer())));
		product.setProductStatus(productStatusRepository.findByName(requestDto.getProductStatus())
				.orElseThrow(() -> new RuntimeException("존재하지 않는 상품 상태입니다: " + requestDto.getProductStatus())));
		product.setContent(requestDto.getContent());
		product.setPrice(requestDto.getPrice());
		productRepository.flush();

		return toDetail(product);
	}

	@Override
	@Transactional
	public void deleteProduct(CustomUserDetails userDetails, Long productNo) {
		Product product = findEditableProduct(findUser(userDetails), productNo);
		// 주문 이력(order_item)이 상품을 참조하므로 실제 삭제 대신 soft delete
		// 삭제된 상품은 상품 목록·배정·구매사 카탈로그·발주에서 제외됨 (과거 주문 상세에는 그대로 표시)
		product.setIsDeleted(true);
	}

	// 회사관리자(2) + 우리 회사 상품 + 삭제되지 않은 상품만 수정 가능
	private Product findEditableProduct(User user, Long productNo) {
		if (!RoleUtils.hasRole(user, RoleUtils.COMPANY_ADMIN)) {
			throw new RuntimeException("상품 수정·삭제는 회사관리자만 할 수 있습니다.");
		}
		CompanyUtils.requireAffiliated(user);
		Product product = productRepository.findByProductNoAndIsDeletedFalse(productNo)
				.orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다."));
		if (!product.getCompany().getCompanyNo().equals(user.getCompany().getCompanyNo())) {
			throw new RuntimeException("우리 회사 상품만 수정·삭제할 수 있습니다.");
		}
		return product;
	}

	private User findUser(CustomUserDetails userDetails) {
		return userRepository.findById(userDetails.getUser().getUserNo())
				.orElseThrow(() -> new RuntimeException("유저를 찾을 수 없습니다."));
	}
}

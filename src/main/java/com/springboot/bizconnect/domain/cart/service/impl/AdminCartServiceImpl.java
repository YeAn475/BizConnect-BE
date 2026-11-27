package com.springboot.bizconnect.domain.cart.service.impl;

import java.util.ArrayList;
import java.util.List;

import com.springboot.bizconnect.domain.cart.dto.list.CompanyProductListRequestDto;
import com.springboot.bizconnect.domain.cart.dto.list.CompanyProductListResponseDto;
import com.springboot.bizconnect.domain.cart.dto.update.UpdateCartProductRequestDto;
import com.springboot.bizconnect.domain.cart.dto.update.UpdateCartProductResponseDto;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import com.springboot.bizconnect.domain.alarm.service.AlarmService;
import com.springboot.bizconnect.domain.auth.CustomUserDetails;
import com.springboot.bizconnect.domain.cart.dto.assign.AssignProductRequestDto;
import com.springboot.bizconnect.domain.cart.dto.assign.AssignProductResponseDto;
import com.springboot.bizconnect.domain.cart.dto.list.ProductAdminCartListRequestDto;
import com.springboot.bizconnect.domain.cart.dto.list.ProductAdminCartListResponseDto;
import com.springboot.bizconnect.domain.cart.repository.CompanyProductCartRepository;
import com.springboot.bizconnect.domain.cart.service.AdminCartService;
import com.springboot.bizconnect.domain.company.repository.CompanyRepository;
import com.springboot.bizconnect.domain.product.repository.ProductRepository;
import com.springboot.bizconnect.entity.Company;
import com.springboot.bizconnect.entity.CompanyProductCart;
import com.springboot.bizconnect.entity.Product;
import com.springboot.bizconnect.enums.AlarmType;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;

@Service
@Transactional
@RequiredArgsConstructor
public class AdminCartServiceImpl implements AdminCartService{
	
	private final CompanyProductCartRepository companyProductCartRepository;
    private final ProductRepository productRepository;
    private final CompanyRepository companyRepository;
    private final AlarmService alarmService;
    private final com.springboot.bizconnect.domain.connection.service.ConnectionService connectionService;
    private final com.springboot.bizconnect.domain.connection.repository.CompanyConnectionRepository connectionRepository;
   
    
	@Override
	public AssignProductResponseDto assignProduct(CustomUserDetails userDetails, AssignProductRequestDto requestDto) {
		if (userDetails.getUser().getRole().getRoleNo() != 3L) {
	        throw new RuntimeException("해당 기능을 수행할 권한이 없습니다. (관리자 전용)");
	    }
		
		Long supplierCompanyNo = userDetails.getUser().getCompany().getCompanyNo();
		Company supplierCompany = companyRepository.findById(supplierCompanyNo)
				.orElseThrow(() -> new RuntimeException("공급사 정보를 찾을 수 없습니다."));

		// 거래처 연결(APPROVED)이 있는 구매사에만 배정 가능
		connectionService.requireApproved(requestDto.getBuyerCompanyNo(), supplierCompanyNo);

		Company company = companyRepository.findById(requestDto.getBuyerCompanyNo())
	            .orElseThrow(() -> new RuntimeException("존재하지 않는 회사입니다."));

	    List<CompanyProductCart> cartEntities = new ArrayList<>();
	    List<String> productNamesList = new ArrayList<>(); // 변수명 소문자로 권장

	    for (Long pNo : requestDto.getProductNo()) {
	        // 삭제된 상품은 배정 불가
	        Product product = productRepository.findByProductNoAndIsDeletedFalse(pNo)
	                .orElseThrow(() -> new RuntimeException("상품을 찾을 수 없습니다."));

	        Long statusNo = product.getProductStatus().getProductStatusNo();
	        if (statusNo == 3 || statusNo == 5) {
	            throw new RuntimeException(product.getName() + "은(는) 배정할 수 없는 상품입니다. (단종 또는 비공개)");
	        }

	        CompanyProductCart cart = CompanyProductCart.builder()
					.no(new CompanyProductCart.CompanyProductNo(supplierCompanyNo, requestDto.getBuyerCompanyNo(), pNo))
					.supplierCompany(supplierCompany)
					.buyerCompany(company)  // company → buyerCompany
					.product(product)
					.isUsed(true)
					.build();

	        cartEntities.add(cart);
	        productNamesList.add(product.getName()); // 리스트에 이름 추가
	    }


	    // 해당 회사에 cart추가 됐다고 확인 알람 전송로직
        String alarmTitle = "신규 상품 배정 알림";
        String alarmContent = String.format("[%s] 외 %d건의 상품이 배정되었습니다. 장바구니를 확인해 주세요.", 
                                            productNamesList.get(0), productNamesList.size() - 1);
        
        // 작성하신 sendToCompanyMembers 활용
        alarmService.sendToCompanyMembers(
        	    userDetails.getUser(),        // 1. .getUserNo()를 빼고 User 객체 자체를 전달
        	    requestDto.getBuyerCompanyNo(),   // 2. 수신 회사 번호
        	    alarmTitle,                  // 3. 제목
        	    alarmContent,                // 4. 내용
        	    AlarmType.GENERAL            // 5. 누락됐던 알람 타입 추가
        );
        
       
        companyProductCartRepository.saveAll(cartEntities);

	    return AssignProductResponseDto.builder()
	            .productName(productNamesList)
	            .build();
	}

	@Override
	public List<ProductAdminCartListResponseDto> getCompanyCartList(CustomUserDetails userDetails, ProductAdminCartListRequestDto requestDto) {
		if (userDetails.getUser().getRole().getRoleNo() != 3L) {
	        throw new RuntimeException("해당 기능을 수행할 권한이 없습니다. (관리자 전용)");
	    }
		// 존재하는 회사인지 조건
		Long supplierCompanyNo = userDetails.getUser().getCompany().getCompanyNo();

		PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());

		// 기존: 상품이 배정된 구매사만 → 수락했지만 아직 배정 전인 거래처가 안 보였음
		return connectionRepository.findBuyers(supplierCompanyNo, com.springboot.bizconnect.enums.ApprovalStatus.APPROVED, pageRequest)
				.map(company -> ProductAdminCartListResponseDto.builder()
						.buyerCompanyNo(company.getCompanyNo())
						.buyerCompanyName(company.getName())
						.build())
				.getContent();
	}

	@Override
	public List<CompanyProductListResponseDto> getCompanyCart(CustomUserDetails userDetails, Long buyerCompanyNo, CompanyProductListRequestDto requestDto) {
		if (userDetails.getUser().getRole().getRoleNo() != 3L) {
			throw new RuntimeException("해당 기능을 수행할 권한이 없습니다. (관리자 전용)");
		}

		Long supplierCompanyNo = userDetails.getUser().getCompany().getCompanyNo();
		PageRequest pageRequest = PageRequest.of(requestDto.getPage(), requestDto.getSize());



		return companyProductCartRepository.findByNo_SupplierCompanyNoAndNo_BuyerCompanyNoAndProduct_IsDeletedFalse(supplierCompanyNo, buyerCompanyNo, pageRequest)
				.map(cart -> CompanyProductListResponseDto.builder()
						.productNo(cart.getProduct().getProductNo())
						.name(cart.getProduct().getName())
						.imageUrl(cart.getProduct().getImageUrl())
						.isUsed(cart.getIsUsed())
						.build())
				.getContent();
	}

	@Override
	public UpdateCartProductResponseDto UpdateCompanyProductCart(CustomUserDetails userDetails, UpdateCartProductRequestDto requestDto) {
		Long supplierCompanyNo = userDetails.getUser().getCompany().getCompanyNo();
		int updatedCount = 0;

		for (Long productNo : requestDto.getProductNos()) {
			CompanyProductCart cart = companyProductCartRepository
					.findByNo_SupplierCompanyNoAndNo_BuyerCompanyNoAndNo_ProductNo(
							supplierCompanyNo,
							requestDto.getBuyerCompanyNo(),
							productNo)
					.orElseThrow(() -> new RuntimeException("해당 상품이 장바구니에 존재하지 않습니다: " + productNo));

			cart.setIsUsed(!cart.getIsUsed());
			companyProductCartRepository.save(cart);
			updatedCount++;
		}

		return new UpdateCartProductResponseDto(updatedCount + "개 상품의 사용 여부가 변경되었습니다.");
	}
}

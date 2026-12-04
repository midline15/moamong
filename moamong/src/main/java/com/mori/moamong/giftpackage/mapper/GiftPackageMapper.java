
package com.mori.moamong.giftpackage.mapper;

import java.util.HashMap;
import java.util.List;

import org.apache.ibatis.annotations.Mapper;

import com.mori.moamong.dto.GiftPackage;
import com.mori.moamong.dto.GiftPackageExtra;
import com.mori.moamong.dto.GiftPackageExtraOption;
import com.mori.moamong.dto.GiftPackageItem;
import com.mori.moamong.dto.GiftPackageItemOption;
import com.mori.moamong.dto.PackageImage;

@Mapper
public interface GiftPackageMapper {

	// 패키지 조회
	List<GiftPackage> selectPackageList(HashMap<String, Object> map);

	List<GiftPackage> selectPackageListByGrade(HashMap<String, Object> map);

	int selectPackageCountByGrade(HashMap<String, Object> map);

	GiftPackage selectPackageInfo(HashMap<String, Object> map);

	int updatePackageViewCount(HashMap<String, Object> map);

	// 일반 패키지 구성 상품 조회
	List<GiftPackageItem> selectPackageItemList(HashMap<String, Object> map);

	List<GiftPackageItemOption> selectPackageItemOptionList(HashMap<String, Object> map);

	// 관리자 패키지 구성 상품 조회
	List<GiftPackageItem> selectAdminPackageItemList(HashMap<String, Object> map);

	// 관리자 패키지 구성 상품 상태 검증
	int selectUnavailablePackageItemCount(HashMap<String, Object> map);

	int selectUnavailablePackageProductCount(HashMap<String, Object> map);

	// 패키지 추가 옵션 조회
	List<GiftPackageExtra> selectPackageExtraList(HashMap<String, Object> map);

	List<GiftPackageExtraOption> selectPackageExtraOptionList(HashMap<String, Object> map);

	// 관리자 패키지 목록
	List<HashMap<String, Object>> selectAdminPackageList(HashMap<String, Object> map);

	int selectAdminPackageCount(HashMap<String, Object> map);

	// 패키지 상태 동기화
	int updatePackageStatusByProduct();

	// 패키지 등록
	int insertPackage(HashMap<String, Object> map);

	int insertPackageItem(HashMap<String, Object> map);

	int insertPackageItemOption(HashMap<String, Object> map);

	int insertPackageTarget(HashMap<String, Object> map);

	int insertPackagePurpose(HashMap<String, Object> map);

	int insertPackageExtra(HashMap<String, Object> map);

	int insertPackageExtraOption(HashMap<String, Object> map);

	int insertPackageImage(HashMap<String, Object> map);

	// 패키지 부가 정보 조회
	List<HashMap<String, Object>> selectPackageTargetList(HashMap<String, Object> map);

	List<HashMap<String, Object>> selectPackagePurposeList(HashMap<String, Object> map);

	List<PackageImage> selectPackageImageList(HashMap<String, Object> map);

	// 패키지 수정
	int updatePackage(HashMap<String, Object> map);

	int updatePackageItem(HashMap<String, Object> map);

	// 패키지 구성 상품 옵션 삭제
	int deletePackageItemOptionById(HashMap<String, Object> map);

	int deletePackageItemById(HashMap<String, Object> map);

	// 패키지 대상 및 목적 삭제
	int deletePackageTarget(HashMap<String, Object> map);

	int deletePackagePurpose(HashMap<String, Object> map);

	// 패키지 추가 옵션 삭제
	int deletePackageExtraOption(HashMap<String, Object> map);

	int deletePackageExtra(HashMap<String, Object> map);

	// 패키지 이미지 관리
	int updatePackageImageOrder(HashMap<String, Object> map);

	int deletePackageImageById(HashMap<String, Object> map);

	// 패키지 삭제
	int deletePackage(HashMap<String, Object> map);

    // 전체보기
    List<GiftPackage> selectPackageListAll(HashMap<String, Object> map);

    int selectPackageCountAll(HashMap<String, Object> map);
    
    List<GiftPackageItemOption> selectAdminPackageItemOptionList(HashMap<String, Object> map);

}

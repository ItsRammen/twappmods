(() => {
    'use strict';

    function pageType() {
        if (window.top !== window || location.protocol !== 'https:' || location.port) return null;
        if (location.hostname === 'sales.vscinemas.com.tw') {
            const path = location.pathname.toLowerCase().replace(/\/$/, '');
            if ([
                '/vieshowticket/mobile',
                '/vieshowtickett2/redeem', '/vieshowtickett2/redeem/login', '/vieshowtickett2/redeempoints',
                '/livetickett2/redeem', '/livetickett2/redeem/login',
            ].includes(path)) return 'redeem';
        }
        if (location.hostname === 'ws.vscinemas.com.tw' &&
            /^\/service\/VieShowDeposit\//i.test(location.pathname)) return 'deposit';
        if (location.hostname === 'www.vscinemas.com.tw' &&
            location.pathname.toLowerCase() === '/ishow/index.aspx') return 'benefits';
        return null;
    }

    const page = pageType();
    if (!page) return 'route';
    if (!document.body) return 'body';
    if (window.__vieshowEnglishPage === page) return 'already';
    let translatedCount = 0;

    const redeem = {
        '會員資料': 'Member details',
        'iShow點數': 'iShow points',
        'iShow 點數': 'iShow points',
        '儲值金餘額': 'Stored balance',
        '我的票券/餐飲/贈品': 'My tickets, food & gifts',
        '我的票券/餐飲/禮品': 'My tickets, food & gifts',
        '名稱': 'Name',
        '品名': 'Item',
        '數量': 'Qty',
        '到期日': 'Expires',
        '兌換專區': 'Redeem points',
        '兌換點數': 'Redeem points',
        '獎勵品兌換': 'Redeem rewards',
        '訂票首頁': 'Booking home',
        '會員服務': 'Member services',
        '會員儲值': 'Top up',
        '操作說明': 'Booking guide',
        '訂票記錄': 'Booking history',
        '請輸入會員資料': 'Enter your member details',
        '請先登入': 'Sign in first',
        '請先登入會員才能進行商品兌換。': 'Sign in to redeem rewards.',
        '*帳號': '*Account',
        '*密碼': '*Password',
        '*驗證碼(區分大小寫)': '*Verification code (case-sensitive)',
        '登入': 'Sign in',
        '忘記密碼?': 'Forgot your password?',
        '我知道了。': 'OK',
        '商品名稱': 'Reward name',
        '領取影城': 'Pickup cinema',
        '查詢': 'Search',
        '威秀影城電影票': 'Vie Show tickets',
        'MUVIE CINEMAS電影票': 'MUVIE CINEMAS tickets',
        '威秀影城餐飲券': 'Vie Show food vouchers',
        'MUVIE CINEMAS餐飲券': 'MUVIE CINEMAS food vouchers',
        '威秀影城餐飲類': 'Vie Show food & drinks',
        'MUVIE CINEMAS餐飲類': 'MUVIE CINEMAS food & drinks',
        '庫存數量': 'Available',
        '我要兌換': 'Redeem',
        '我要兌換商品': 'Redeem',
        '立即兌換': 'Redeem',
        '兌換': 'Redeem',
        '點': 'pts',
        '元': 'NTD',
        '份': 'item(s)',
        '張': 'ticket(s)',
        '新年首映禮_中可小爆': 'New Year Coke & popcorn',
        '新年首映禮_中可小爆 x1': 'New Year Coke & popcorn ×1',
        'GOLD CLASS頂級影廳尊享專屬禮遇': 'Gold Class exclusive gift',
        'GOLD CLASS頂級影廳尊享專屬禮御': 'Gold Class exclusive gift',
        '大杯可樂': 'Large Coke',
        '中杯可樂': 'Medium Coke',
        '小杯可樂': 'Small Coke',
        '大爆米花': 'Large popcorn',
        '中爆米花': 'Medium popcorn',
        '小爆米花': 'Small popcorn',
        '熱狗堡': 'Hot dog',
        '吉拿棒': 'Churros',
        '熱英式紅茶': 'Hot English breakfast tea',
        '熱伯爵紅茶': 'Hot Earl Grey tea',
        '熱四紅果茶': 'Hot four-berry tea',
        '熱美式咖啡': 'Hot Americano',
        '冰美式咖啡': 'Iced Americano',
        '熱拿鐵咖啡': 'Hot latte',
        '冰拿鐵咖啡': 'Iced latte',
        '雙醬薯條': 'Fries with two sauces',
        '酥炸洋蔥圈': 'Crispy onion rings',
        '柳橙鳳梨慢磨果汁': 'Cold-pressed orange and pineapple juice',
        '冰阿拉比卡經典美式': 'Iced Arabica Americano',
        '熱阿拉比卡經典美式': 'Hot Arabica Americano',
        '冰阿拉比卡經典拿鐵': 'Iced Arabica latte',
        '熱阿拉比卡經典拿鐵': 'Hot Arabica latte',
        '吉拿棒佐熱戀藍莓': 'Churros with blueberry sauce',
        '皇家9%黑鑽松露焗烤熱狗堡': 'Black truffle cheese hot dog',
        '墨西哥金黃脆片熔岩熱狗堡': 'Mexican lava crunch hot dog',
    };
    const deposit = {
        '儲值資訊': 'Top-up details',
        '會員卡號': 'Membership card number',
        '目前餘額': 'Current balance',
        '儲值金額': 'Top-up amount',
        '付款人資訊': 'Payer details',
        '會員信箱': 'Member email',
        '信用卡資訊': 'Credit card details',
        '信用卡卡號': 'Card number',
        '請輸入信用卡卡號': 'Enter card number',
        '卡片安全碼': 'Card security code',
        '請輸入安全碼': 'Enter security code',
        '請輸入卡片安全碼': 'Enter security code',
        '卡片到期日': 'Card expiry date',
        '月份': 'Month',
        '年份': 'Year',
        '付款金額': 'Amount due',
        '線上儲值-威秀影城付款政策': 'Vie Show online top-up payment policy',
        '我同意上述威秀影城付款政策': 'I agree to the Vie Show payment policy above',
        '取消返回': 'Cancel and go back',
        '確認付款': 'Confirm payment',
        '前往付款': 'Continue to payment',
        '請注意此交易金額將於線上儲值步驟完成後，即刻於您的信用卡帳戶中進行線上付款。':
            'Your credit card will be charged immediately when you complete this online top-up.',
        '其他未盡事項依威秀影城公告為主。':
            'For other matters, refer to Vie Show Cinemas’ official announcements.',
    };

    const benefits = {
        '卡友好康': 'iShow benefits',
        '會員優惠': 'Member benefits',
        '會員專區': 'Membership',
        '會員登入': 'Member sign-in',
        '會員服務': 'Member services',
        '會員介紹': 'About iShow',
        '會員活動': 'Member events',
        '會員Q&A': 'Membership FAQ',
        '會員權益': 'Membership terms',
        '申辦會員': 'Join iShow',
        '加入iShow': 'Join iShow',
        'iShow專區': 'iShow membership',
        '常見問題': 'FAQ',
        '會員問題': 'Membership FAQ',
        '點數兌換': 'Redeem points',
        '影城介紹': 'Cinemas',
        '電影介紹': 'Movies',
        '映演品牌': 'Cinema formats',
        '餐飲與商品': 'Food & merchandise',
        '影城餐飲': 'Cinema concessions',
        '影城公告': 'Cinema announcements',
        '活動公告': 'Events & announcements',
        '服務專線': 'Customer service',
        '線上訂票': 'Book tickets',
        '場次查詢': 'Showtimes',
        '入場須知': 'Admission information',
        '電影分級': 'Film ratings',
        '快速訂票': 'Quick booking',
        '電影院，帶領我們環遊全世界，欣賞異國美景，體驗聲光音效。':
            'Travel the world on the big screen and experience new sights and sounds.',
        '電影裡的戀愛密語，與我們故事重疊對映，人生乍現萬種風情。':
            'The stories on screen can reflect the romance and variety of our own lives.',
        '更帶領 iShow會員體驗全世界，擁抱各類新品，累積萬千點數。':
            'iShow members can discover new products and earn points along the way.',
        '加入 iShow會員，觀影消費不只回饋點數贈送電影票，我們帶你體驗全世界！':
            'Join iShow to earn points and movie ticket rewards as you explore the world through film.',
        '(持團體電影優待券、特殊活動票券、經濟餐飲/豪華餐飲兌換券、電影交換券及包廳團券，每張票/券可累積 iShow點數 2點。若持團體電影優待券加價觀影，該加價金額恕無法累積 iShow點數。)':
            'Group discount vouchers, special event tickets, economy or deluxe concession vouchers, movie exchange vouchers, and private screening group vouchers earn 2 iShow points each. Surcharges paid with a group discount voucher do not earn points.',
        'iShow點數達指定門檻即可兌換電影票、餐飲、會員限定贈品…等。':
            'Redeem iShow points for tickets, concessions, and members-only gifts once you have enough points.',
        'HAPPY GO是台灣首家跨產業會員經營的紅利點數平台，結合超過４,000個品牌、80萬實體與虛擬店舖，藉由點數整合多元服務，滿足食衣住行娛樂等生活消費需求。':
            'HAPPY GO is a Taiwanese rewards program covering more than 4,000 brands and 800,000 physical and online stores.',
        '不定期可享販賣部特殊商品、NT Live、威秀影城零秒差直播…等特殊映演搶先購買資格及專屬優惠。':
            'Members may get early access and exclusive offers for limited concession items, NT Live, Vie Show live broadcasts, and other special screenings.',
        '註：GOLD CLASS頂級影廳之儲值金會員票票價，需另搭配 $260餐飲抵用券，詳情請洽各影城。':
            'Gold Class stored-balance member tickets require a separate NT$260 concession voucher. Ask your cinema for details.',
        '-iShow卡-': 'iShow card',
        '發行機構：威秀影城股份有限公司': 'Issuer: Vie Show Cinemas Co., Ltd.',
        '負責人：王超立': 'Responsible representative: Wang Chao-li',
        '統一編號：16086448': 'Business registration no. 16086448',
        '聯絡地址：台北市信義區松仁路3號8樓': 'Contact address: 8F, No. 3, Songren Rd., Xinyi District, Taipei',
        '本公司發行之iShow會員儲值卡由中國信託商業銀行提供足額履約保證，即以iShow會員儲值卡之餘額為限，保證期間自儲值日起13個月止，保證期間屆至後自動解除全部保證責任。':
            'CTBC Bank provides a guarantee up to the iShow card’s stored balance. Each top-up is covered for 13 months from its date, after which the guarantee ends automatically.',
        '消費者因持有本公司iShow會員儲值卡而享有之相關權益，請詳閱本公司網站上「':
            'For the benefits and terms of your iShow stored-value card, see “',

        '看電影集點數．雙重集賺更多': 'Earn iShow and HAPPY GO points',
        'iShow會員出示官方APP虛擬條碼或實體卡即享優惠': 'Show your iShow app barcode or physical card for member benefits',
        '多元平台EASY購': 'Ways to pay and top up',
        '影城臨櫃/官方網站/官方APP 皆可儲值與消費': 'Top up and pay at the cinema, on the website, or in the app',
        '影城自動取/購票機 可使用信用卡、儲值金購票購餐': 'Use a credit card or stored balance for tickets and food at cinema kiosks',
        '會員分級獨享禮遇': 'Membership tier benefits',
        '會員等級': 'Tier',
        '一般影迷': 'Member',
        '黃金影迷': 'Gold',
        '白金影迷': 'Platinum',
        '等級門檻': 'Qualifying spend',
        '免費申辦': 'Free to join',
        '點數回饋': 'Points rewards',
        '新年首映禮': 'New Year reward',
        '忠誠禮': 'Loyalty reward',
        '其他優惠': 'Other benefits',
        '消費享iShow點數 2倍送': 'Earn double iShow points',
        '可樂爆米花單人組合乙份': '1 Coke and popcorn combo',
        '可樂爆米花單人組合乙份 x 2': '2 Coke and popcorn combos',
        '免費電影票乙張 (限一般廳2D)': '1 free standard 2D ticket',
        '免費電影票乙張 x 2 (限一般廳2D)': '2 free standard 2D tickets',
        '限一般廳2D': 'Standard 2D only',
        '不定期獨享活動': 'Occasional members-only events',
        '注意事項': 'Important information',
        '有效期間：12個月。': 'Valid for 12 months.',
        '升級提醒：以E-MAIL通知。': 'Tier upgrades are announced by email.',
        '統計周期：每年 01/01-12/31，依會員當年度有效消費金額進行會員等級調整，並給予不同分級優惠回饋。':
            'Tier benefits are based on qualifying spend in the calendar year, January 1 through December 31.',
        '有效消費金額定義：係指會員於本影城官方通路(含官網、APP、售票處、自動取/購票機)消費，且實際支付予影城之交易金額(包含電影票價、餐飲商品與訂票手續費)。':
            'Qualifying spend is the amount actually paid to Vie Show through its website, app, box office, or kiosks. It includes tickets, concessions, and booking fees.',
        '(1)非影城直接銷售之票券：片商交換券/預售券、外部網站代銷之票券。':
            '(1) Tickets sold outside Vie Show, including distributor exchange vouchers, advance vouchers, and tickets sold by third-party websites.',
        '(2)優惠票券類：團體電影優惠券(與其加價升級影片版本之金額)、經濟餐飲兌換券與豪華餐飲兌換券之金額。':
            '(2) Group discount vouchers and their format upgrades, plus economy and deluxe concession vouchers.',
        '(3)特殊活動：包廳/包場之金額。': '(3) Private screenings and auditorium rentals.',
        '白金影迷點數 2倍送：贈送之點數於消費後，由系統即時存入會員帳戶中。':
            'Platinum members receive double points, credited immediately after purchase.',
        '新年首映禮：黃金影迷-可樂爆米花單人組合乙份，白金影迷-免費電影票乙張。於 01/05前(含)放入會員帳戶，並可於同年 12/31(含)前使用完畢。':
            'New Year reward. Gold members receive one Coke and popcorn combo. Platinum members receive one free ticket. Rewards arrive by January 5 and can be used through December 31 of the same year.',
        '忠誠禮：免費電影票乙張+可樂爆米花單人組合乙份；黃金影迷於每年 03/01存入會員帳卡中，白金影迷於每年 03/01及 09/01存入會員帳戶中。電影票及餐飲限當月使用，逾期無效，恕不補發。':
            'The loyalty reward includes one free ticket and one Coke and popcorn combo. Gold members receive it on March 1, and Platinum members receive it on March 1 and September 1. Use it in the month it is issued. Expired rewards are forfeited.',
        '贈送之票券及餐飲欲使用時，請依商品種類至各相關臨櫃出示威秀影城官方 APP 虛擬條碼進行掃描或持卡過卡即可劃位入場或兌換領取。':
            'To use a free ticket or concession reward, show your Vie Show app barcode or physical card at the appropriate cinema counter.',
        '免費電影票僅限於臨櫃兌換一般廳 2D電影，不適用於網路訂位及加價觀賞數位 3D電影或 GOLD CLASS頂級影廳、IMAX、4DX、TITAN SCREEN和MUCROWN頂級影廳等特殊影廳電影。':
            'Free tickets are valid at the cinema counter for standard 2D screenings only. Online booking, 3D, format upgrades, and premium auditoriums are excluded.',

        '不列入累積金額之項目包括：': 'Purchases excluded from qualifying spend:',
        '會員儲值專屬優惠': 'Stored-balance benefits',
        '獨享票價優惠及餐飲折扣': 'Discounts on tickets and concessions',
        '使用儲值金(全額)消費可享有購票優惠及餐飲折扣。': 'Pay in full with your stored balance to receive ticket and concession discounts.',
        '(餐飲折扣僅限臨櫃使用；MUCROWN頂級影廳無購票及餐飲折扣。)': 'Food discounts apply at cinema counters only. MUCROWN ticket and food prices are excluded.',
        '查詢各影城票價': 'Check ticket prices by cinema',
        '會員票價優惠': 'Member ticket prices',
        '影城': 'Cinema',
        '版本/票價': 'Format / price',
        '數位': 'Digital',
        '全票': 'Adult',
        '儲值金會員票': 'Stored-balance member ticket',
        '儲值金會員票(註)': 'Stored-balance member ticket (see note)',
        'IMAX雷射': 'IMAX with Laser',
        'A+廳': 'A+ auditorium',
        'A+ 廳': 'A+ auditorium',
        '會員兌點商品': 'Rewards you can redeem',
        '電影票': 'Movie tickets',
        '2D版': '2D',
        '一般影廳': 'Standard auditorium',
        'GOLD CLASS頂級影廳': 'Gold Class',
        '一般餐飲': 'Food & drinks',
        'GOLD CLASS 餐飲': 'Gold Class food & drinks',
        'MUVIE CINEMAS 餐飲': 'MUVIE CINEMAS food & drinks',
        '大': 'Large',
        '中': 'Medium',
        '小': 'Small',
        '爆米花': 'Popcorn',
        '可樂': 'Coke',
        '熱狗堡': 'Hot dog',
        '吉拿棒': 'Churros',
        '熱英式/熱伯爵/熱四紅果': 'Hot English breakfast, Earl Grey, or red berry tea',
        '熱美式/冰美式': 'Hot or iced Americano',
        '熱拿鐵/冰拿鐵': 'Hot or iced latte',
        '酥炸洋蔥圈': 'Crispy onion rings',
        '雙醬薯條': 'Fries with two sauces',
        '墨西哥金黃脆片熔岩熱狗堡': 'Mexican lava crunch hot dog',
        '冰/熱 阿拉比卡經典美式': 'Hot or iced Arabica Americano',
        '冰/熱 阿拉比卡經典拿鐵': 'Hot or iced Arabica latte',
        '吉拿棒佐熱戀藍莓': 'Churros with blueberry sauce',
        '柳橙鳳梨慢磨果汁': 'Cold-pressed orange and pineapple juice',
        '(限MUCROWN適用)': '(MUCROWN only)',
        '點數兌換注意事項：': 'Points redemption rules:',
        '1.請依照影城操作說明進行點數兌換，商品圖片僅供參考，以實物為主。': '1. Follow the cinema’s redemption instructions. Images are illustrative.',
        '(2)於影城販賣部享餐飲單點85折，部份套餐亦享85折優惠。': '(2) Save 15% on individual concession items and selected combos at the cinema.',

        '2.兌換商品不得更換或兌現，請注意兌領期限。': '2. Check the claim deadline. Redeemed items cannot be exchanged or converted to cash.',
        '3.點數一概兌換後更不得退換。': '3. Once redeemed, points cannot be refunded or exchanged.',
        '4.威秀影城/MUVIE CINEMAS保有活動商品最終更換與解釋權利。': '4. Vie Show and MUVIE CINEMAS may change promotional rewards and interpret the offer rules.',
        'MUVIE CINEMAS 台北松仁': 'MUVIE CINEMAS Taipei A13',
        '台北信義': 'Taipei Hsin Yi',
        '台北京站': 'Taipei Qsquare',
        '台北南港LaLaport': 'Nangang LaLaport',
        '台北西門': 'Taipei Ximen',
        '板橋大遠百': 'Banqiao Mega City',
        '新店裕隆城': 'Yulon City',
        '中和環球': 'Zhonghe Global Mall',
        '林口MITSUI OUTLET PARK': 'Linkou Mitsui Outlet Park',
        '桃園統領': 'Taoyuan Tonlin',
        '桃園桃知道': 'Taoyuan Landmark',
        '新竹大遠百': 'Hsinchu FE21',
        '新竹巨城': 'Hsinchu Big City',
        '頭份尚順': 'Toufen Shang Shun Mall',
        'MUVIE CINEMAS 台中TIGER CITY': 'MUVIE CINEMAS Taichung Tiger City',
        '台中大遠百': 'Taichung Top City',
        '台中iFG 遠雄廣場': 'Taichung iFG Farglory Plaza',
        '台南大遠百': 'Tainan FE21',
        '台南南紡': 'Tainan T.S. Mall',
        '台南FOCUS': 'Tainan Focus Square',
        '高雄大遠百': 'Kaohsiung FE21',
        '花蓮新天堂樂園': 'Hualien Paradiso',
    };

    function translateBenefit(key) {
        if (Object.hasOwn(benefits, key)) return benefits[key];
        if (key.startsWith('★') && Object.hasOwn(benefits, key.slice(1))) {
            return benefits[key.slice(1)];
        }
        const numbered = /^([1-9]\.)\s*(.+)$/u.exec(key);
        if (numbered && Object.hasOwn(benefits, numbered[2])) {
            return numbered[1] + ' ' + benefits[numbered[2]];
        }
        const savings = /^\(1\)購票優惠至多省([\d,]+)元。\(依各影城公告\)$/u.exec(key);
        if (savings) return '(1) Save up to NT$' + savings[1] + ' on tickets. Check your cinema’s offer.';
        const announcement = /^(\d{4}\/\d{2}\/\d{2})\s*公告$/u.exec(key);
        if (announcement) return 'Published ' + announcement[1];
        const points = /^([\d,]+)\s*點$/u.exec(key);
        if (points) return points[1] + ' points';
        const spend = /^年度有效消費金額達\s*([\d,]+)\s*元$/u.exec(key);
        if (spend) return 'NT$' + spend[1] + ' in qualifying annual spend';
        const earn = /^★?每消費\s*([\d,]+)元即可集一點\s*iShow點數[！!]$/u.exec(key);
        if (earn) return 'Earn 1 iShow point for every NT$' + earn[1] + ' spent.';
        const happyGo = /^★?開通 HAPPY GO會員\s*-\s*每消費\s*([\d,]+)元即可集一點 HAPPY GO點數[！!]$/u.exec(key);
        if (happyGo) return 'Activate HAPPY GO to earn 1 point for every NT$' + happyGo[1] + ' spent.';
        return key;
    }

    function translate(text) {
        const key = text.trim().replace(/\s+/gu, ' ').replace(/\s*\/\s*/gu, '/');
        if (page === 'benefits') {
            const benefitKey = key.replace(/[\u200b\uFEFF]/gu, '');
            const translated = translateBenefit(benefitKey);
            return translated === benefitKey ? text : text.replace(text.trim(), () => translated);
        }
        const labels = page === 'redeem' ? redeem : deposit;
        if (Object.hasOwn(labels, key)) return text.replace(text.trim(), labels[key]);

        if (page === 'deposit') {
            const amount = /^儲值\s*(NT\$[\d,]+)$/u.exec(key);
            if (amount) return 'Top up ' + amount[1];
            const cap = /^[（(]最高儲值金額(?:上限)?為\s*(NT\$[\d,]+)[）)]$/u.exec(key);
            if (cap) return '(Maximum stored balance: ' + cap[1] + ')';
            return text;
        }

        const quantity = /^([\d,]+)\s*(點|份|張)$/u.exec(key);
        if (quantity) return quantity[1] + ' ' + labels[quantity[2]];
        const total = /^([\d,.]+)\s*元$/u.exec(key);
        if (total) return 'NT$' + total[1];
        const count = /^(兌換點數|庫存數量)\s*[：:]?\s*([\d,]*)$/u.exec(key);
        if (count) return (count[1] === '兌換點數' ? 'Points required' : 'Available') + ':' + (count[2] ? ' ' + count[2] : ' ');
        const product = /^(一般影廳|GOLD CLASS頂級影廳|4DX|IMAX|TITAN SCREEN|MUCROWN|ATMOS|A\+廳)\s*(2D|3D)\s*(?:iShow\s*兌點票|電影票)$/u.exec(key);
        if (product) {
            const formats = { '一般影廳': 'Standard', 'GOLD CLASS頂級影廳': 'Gold Class', 'A+廳': 'A+' };
            return (formats[product[1]] || product[1]) + ' ' + product[2] + ' iShow rewards ticket';
        }
        return text;
    }

    const attributes = ['placeholder', 'aria-label', 'title'];
    if (page === 'benefits') attributes.push('alt');
    const ignored = 'script, style, template, noscript, textarea, iframe, [contenteditable], option:not([value])';

    const benefitBlocks = 'p, li, td, th, h1, h2, h3, h4, h5, h6, a, button, label';
    const nonInlineBenefitChild = ':not(span, strong, em, b, i, u, small, br, font, mark, sub, sup)';

    function localizeBenefitBlock(element) {
        if (!element || !element.matches(benefitBlocks) || element.closest(ignored) ||
            element.querySelector(nonInlineBenefitChild)) return;

        // A single phrase can span several formatting elements. Keep the
        // elements, breaks, and controls in place and edit only text nodes.
        const walker = document.createTreeWalker(element, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
        let run = [];
        function translateRun() {
            if (run.length < 2) return;
            const leading = run.find(node => node.data.trim());
            if (!leading) return;
            const original = run.map(node => node.data).join('');
            const translated = translate(original);
            if (translated === original) return;
            for (const node of run) node.data = node === leading ? translated : '';
            translatedCount++;
        }
        for (let node = walker.nextNode(); node; node = walker.nextNode()) {
            if (node.nodeType === Node.ELEMENT_NODE && node.localName === 'br') {
                translateRun();
                run = [];
            } else if (node.nodeType === Node.TEXT_NODE) {
                run.push(node);
            }
        }
        translateRun();
    }

    function localizeText(node) {
        if (!node.parentElement || node.parentElement.closest(ignored)) return;
        const translated = translate(node.data);
        if (translated !== node.data) {
            node.data = translated;
            translatedCount++;
        }
    }

    function localizeElement(element) {
        if (element.closest(ignored)) return;
        if (page === 'benefits') localizeBenefitBlock(element);
        for (const attribute of attributes) {
            const value = element.getAttribute(attribute);
            if (value === null) continue;
            const translated = translate(value);
            if (translated !== value) {
                element.setAttribute(attribute, translated);
                translatedCount++;
            }
        }
    }

    function walk(root) {
        if (root.nodeType === Node.TEXT_NODE) {
            localizeText(root);
        } else if (root.nodeType === Node.ELEMENT_NODE && !root.closest(ignored)) {
            localizeElement(root);
            const nodes = document.createTreeWalker(root, NodeFilter.SHOW_ELEMENT | NodeFilter.SHOW_TEXT);
            for (let node = nodes.nextNode(); node; node = nodes.nextNode()) {
                if (node.nodeType === Node.TEXT_NODE) localizeText(node);
                else localizeElement(node);
            }
        }
    }

    walk(document.body);
    new MutationObserver(records => {
        if (pageType() !== page) return;
        for (const record of records) {
            if (record.type === 'attributes') {
                localizeElement(record.target);
            } else {
                if (page === 'benefits') {
                    const element = record.type === 'characterData' ? record.target.parentElement : record.target;
                    localizeBenefitBlock(element?.closest(benefitBlocks));
                }
                if (record.type === 'characterData') localizeText(record.target);
                else for (const node of record.addedNodes) walk(node);
            }
        }
    }).observe(document.body, {
        subtree: true, childList: true, characterData: true, attributes: true, attributeFilter: attributes,
    });
    window.__vieshowEnglishPage = page;
    return translatedCount;
})();

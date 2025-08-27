(ns status-im.contexts.wallet.common.scan-account.view
  (:require
    [quo.context]
    [status-im.common.scan-qr-code.view :as scan-qr-code]
    [utils.address :as utils-address]
    [utils.debounce :as debounce]
    [utils.ethereum.eip.eip681 :as eip681]
    [utils.i18n :as i18n]
    [utils.money :as money]))

(defn view
  []
  (let [{:keys [on-result]} (quo.context/use-screen-params)]
    [scan-qr-code/view
     {:title           (i18n/label :t/scan-qr)
      :subtitle        (i18n/label :t/scan-an-address-qr-code)
      :error-message   (i18n/label :t/oops-this-qr-does-not-contain-an-address)
      :validate-fn     #(utils-address/supported-scan-address? %)
      :on-success-scan (fn [result]
                         (let [parsed-uri (eip681/parse-uri result)
                               address    (or (:address parsed-uri)
                                               (utils-address/supported-address->eth-address result))
                               amount     (:amount parsed-uri)
                               value      (:value parsed-uri)
                               amount-in-wei (cond
                                               amount (money/->wei :eth amount)
                                               value  (money/bignumber value)
                                               :else  nil)]
                           (when on-result (on-result address))
                           (debounce/debounce-and-dispatch
                            [:wallet/send-to-address {:address address
                                                      :amount-in-wei (when amount-in-wei (money/to-string amount-in-wei))
                                                      :preserve-from-account? true}]
                            300)))}]))
